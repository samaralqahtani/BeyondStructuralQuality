public void execute() throws BuildException {
    validateConfiguration();
    deleteSingleFile();
    deleteDirectory();
    deleteResourceCollections();
}

private void validateConfiguration() throws BuildException {
    if (usedMatchingTask) {
        log("DEPRECATED - Use of the implicit FileSet is deprecated.  "
            + "Use a nested fileset element instead.", quiet ? Project.MSG_VERBOSE : verbosity);
    }

    if (file == null && dir == null && filesets.size() == 0 && rcs == null) {
        throw new BuildException("At least one of the file or dir "
                                 + "attributes, or a nested resource collection, "
                                 + "must be set.");
    }

    if (quiet && failonerror) {
        throw new BuildException("quiet and failonerror cannot both be "
                                 + "set to true", getLocation());
    }
}

private void deleteSingleFile() {
    if (file != null) {
        if (file.exists()) {
            deleteExistingFile();
        } else if (isDanglingSymlink(file)) {
            deleteDanglingSymlink(file, "file");
        } else {
            log("Could not find file " + file.getAbsolutePath()
                + " to delete.", quiet ? Project.MSG_VERBOSE : verbosity);
        }
    }
}

private void deleteExistingFile() {
    if (file.isDirectory()) {
        log("Directory " + file.getAbsolutePath()
            + " cannot be removed using the file attribute.  "
            + "Use dir instead.", quiet ? Project.MSG_VERBOSE : verbosity);
    } else {
        log("Deleting: " + file.getAbsolutePath());
        if (!delete(file)) {
            handle("Unable to delete file " + file.getAbsolutePath());
        }
    }
}

private void deleteDirectory() {
    if (dir != null && !usedMatchingTask) {
        if (dir.exists() && dir.isDirectory()) {
            deleteExistingDirectory();
        } else if (isDanglingSymlink(dir)) {
            deleteDanglingSymlink(dir, "directory");
        }
    }
}

private void deleteExistingDirectory() {
    if (verbosity == Project.MSG_VERBOSE) {
        log("Deleting directory " + dir.getAbsolutePath());
    }
    removeDir(dir);
}

private void deleteDanglingSymlink(File target, String type) {
    log("Trying to delete " + type + " " + target.getAbsolutePath()
        + " which looks like a broken symlink.",
        quiet ? Project.MSG_VERBOSE : verbosity);
    if (!delete(target)) {
        handle("Unable to delete " + type + " " + target.getAbsolutePath());
    }
}

private void deleteResourceCollections() {
    Resources resourcesToDelete = createResourcesToDelete();
    Resources filesetDirs = createFilesetDirs();
    
    FileSet implicit = processImplicitFileset(filesetDirs);
    
    processFilesets(resourcesToDelete, filesetDirs);
    addRcsToResources(resourcesToDelete);
    
    try {
        deleteResources(resourcesToDelete);
    } catch (Exception e) {
        handle(e);
    } finally {
        cleanupImplicitFileset(implicit);
    }
}

private Resources createResourcesToDelete() {
    Resources resourcesToDelete = new Resources();
    resourcesToDelete.setProject(getProject());
    resourcesToDelete.setCache(true);
    return resourcesToDelete;
}

private Resources createFilesetDirs() {
    Resources filesetDirs = new Resources();
    filesetDirs.setProject(getProject());
    filesetDirs.setCache(true);
    return filesetDirs;
}

private FileSet processImplicitFileset(Resources filesetDirs) {
    FileSet implicit = null;
    if (usedMatchingTask && dir != null && dir.isDirectory()) {
        implicit = getImplicitFileSet();
        implicit.setProject(getProject());
        filesets.add(implicit);
    }
    return implicit;
}

private void processFilesets(Resources resourcesToDelete, Resources filesetDirs) {
    final int size = filesets.size();
    for (int i = 0; i < size; i++) {
        FileSet fs = (FileSet) filesets.get(i);
        processFileset(fs, resourcesToDelete, filesetDirs);
    }
}

private void processFileset(FileSet fs, Resources resourcesToDelete, Resources filesetDirs) {
    FileSet processedFs = prepareFileset(fs);
    if (processedFs == null) return;
    
    final File fsDir = processedFs.getDir();
    if (!processedFs.getErrorOnMissingDir() && (fsDir == null || !fsDir.exists())) {
        return;
    }
    
    if (fsDir == null) {
        throw new BuildException("File or Resource without directory or file specified");
    } else if (!fsDir.isDirectory()) {
        handle("Directory does not exist: " + fsDir);
    } else {
        processValidFileset(processedFs, fsDir, resourcesToDelete, filesetDirs);
    }
}

private FileSet prepareFileset(FileSet fs) {
    if (fs.getProject() == null) {
        log("Deleting fileset with no project specified;"
            + " assuming executing project", Project.MSG_VERBOSE);
        try {
            FileSet cloned = (FileSet) fs.clone();
            cloned.setProject(getProject());
            return cloned;
        } catch (Exception e) {
            handle(e);
            return null;
        }
    }
    return fs;
}

private void processValidFileset(FileSet fs, File fsDir, Resources resourcesToDelete, Resources filesetDirs) {
    DirectoryScanner ds = fs.getDirectoryScanner();
    final String[] files = ds.getIncludedFiles();
    
    resourcesToDelete.add(createFileResourceCollection(fsDir, files));
    
    if (includeEmpty) {
        filesetDirs.add(new ReverseDirs(getProject(), fsDir, ds.getIncludedDirectories()));
    }

    if (removeNotFollowedSymlinks) {
        processNotFollowedSymlinks(ds);
    }
}

private ResourceCollection createFileResourceCollection(final File fsDir, final String[] files) {
    return new ResourceCollection() {
        public boolean isFilesystemOnly() {
            return true;
        }
        public int size() {
            return files.length;
        }
        public Iterator iterator() {
            return new FileResourceIterator(getProject(), fsDir, files);
        }
    };
}

private void processNotFollowedSymlinks(DirectoryScanner ds) {
    String[] n = ds.getNotFollowedSymlinks();
    if (n.length > 0) {
        String[] links = new String[n.length];
        System.arraycopy(n, 0, links, 0, n.length);
        Arrays.sort(links, ReverseDirs.REVERSE);
        deleteSymlinks(links);
    }
}

private void deleteSymlinks(String[] links) {
    for (int l = 0; l < links.length; l++) {
        try {
            SYMLINK_UTILS.deleteSymbolicLink(new File(links[l]), this);
        } catch (java.io.IOException ex) {
            handle(ex);
        }
    }
}

private void addRcsToResources(Resources resourcesToDelete) {
    if (rcs != null) {
        Restrict exists = new Restrict();
        exists.add(EXISTS);
        exists.add(rcs);
        Sort s = new Sort();
        s.add(REVERSE_FILESYSTEM);
        s.add(exists);
        resourcesToDelete.add(s);
    }
}

private void deleteResources(Resources resourcesToDelete) throws Exception {
    if (resourcesToDelete.isFilesystemOnly()) {
        for (Iterator iter = resourcesToDelete.iterator(); iter.hasNext();) {
            deleteResource((Resource) iter.next());
        }
    } else {
        handle(getTaskName() + " handles only filesystem resources");
    }
}

private void deleteResource(Resource r) throws Exception {
    File f = ((FileProvider) r.as(FileProvider.class)).getFile();
    if (!f.exists()) {
        return;
    }
    if (!(f.isDirectory()) || f.list().length == 0) {
        log("Deleting " + f, verbosity);
        if (!delete(f) && failonerror) {
            handle("Unable to delete "
                + (f.isDirectory() ? "directory " : "file ") + f);
        }
    }
}

private void cleanupImplicitFileset(FileSet implicit) {
    if (implicit != null) {
        filesets.remove(implicit);
    }
}