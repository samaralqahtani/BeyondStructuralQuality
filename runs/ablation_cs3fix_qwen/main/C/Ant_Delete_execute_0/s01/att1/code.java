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
            if (file.isDirectory()) {
                log("Directory " + file.getAbsolutePath()
                    + " cannot be removed using the file attribute.  "
                    + "Use dir instead.", quiet ? Project.MSG_VERBOSE : verbosity);
            } else {
                deleteExistingFile();
            }
        } else if (isDanglingSymlink(file)) {
            deleteDanglingSymlink(file, "file");
        } else {
            log("Could not find file " + file.getAbsolutePath()
                + " to delete.", quiet ? Project.MSG_VERBOSE : verbosity);
        }
    }
}

private void deleteExistingFile() {
    log("Deleting: " + file.getAbsolutePath());
    if (!delete(file)) {
        handle("Unable to delete file " + file.getAbsolutePath());
    }
}

private void deleteDanglingSymlink(File symlinkFile, String type) {
    log("Trying to delete " + type + " " + symlinkFile.getAbsolutePath()
        + " which looks like a broken symlink.",
        quiet ? Project.MSG_VERBOSE : verbosity);
    if (!delete(symlinkFile)) {
        handle("Unable to delete " + type + " " + symlinkFile.getAbsolutePath());
    }
}

private void deleteDirectory() {
    if (dir != null && !usedMatchingTask) {
        if (dir.exists() && dir.isDirectory()) {
            if (verbosity == Project.MSG_VERBOSE) {
                log("Deleting directory " + dir.getAbsolutePath());
            }
            removeDir(dir);
        } else if (isDanglingSymlink(dir)) {
            deleteDanglingSymlink(dir, "directory");
        }
    }
}

private void deleteResourceCollections() {
    Resources resourcesToDelete = createResourcesToDelete();
    Resources filesetDirs = createFilesetDirectories();
    
    FileSet implicit = processFilesets(resourcesToDelete, filesetDirs);
    
    try {
        addRcsToResources(resourcesToDelete);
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

private Resources createFilesetDirectories() {
    Resources filesetDirs = new Resources();
    filesetDirs.setProject(getProject());
    filesetDirs.setCache(true);
    return filesetDirs;
}

private FileSet processFilesets(Resources resourcesToDelete, Resources filesetDirs) {
    FileSet implicit = handleImplicitFileset();
    
    for (int i = 0; i < filesets.size(); i++) {
        FileSet fs = (FileSet) filesets.get(i);
        processFileset(fs, resourcesToDelete, filesetDirs);
    }
    
    resourcesToDelete.add(filesetDirs);
    return implicit;
}

private FileSet handleImplicitFileset() {
    FileSet implicit = null;
    if (usedMatchingTask && dir != null && dir.isDirectory()) {
        implicit = getImplicitFileSet();
        implicit.setProject(getProject());
        filesets.add(implicit);
    }
    return implicit;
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
            fs = (FileSet) fs.clone();
            fs.setProject(getProject());
        } catch (CloneNotSupportedException e) {
            // This shouldn't happen since FileSet implements Cloneable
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
        filesetDirs.add(new ReverseDirs(getProject(), fsDir,
                                        ds.getIncludedDirectories()));
    }

    if (removeNotFollowedSymlinks) {
        deleteNotFollowedSymlinks(ds);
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

private void deleteNotFollowedSymlinks(DirectoryScanner ds) {
    String[] n = ds.getNotFollowedSymlinks();
    if (n.length > 0) {
        String[] links = new String[n.length];
        System.arraycopy(n, 0, links, 0, n.length);
        Arrays.sort(links, ReverseDirs.REVERSE);
        for (int l = 0; l < links.length; l++) {
            try {
                SYMLINK_UTILS.deleteSymbolicLink(new File(links[l]), this);
            } catch (java.io.IOException ex) {
                handle(ex);
            }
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
            Resource r = (Resource) iter.next();
            File f = ((FileProvider) r.as(FileProvider.class)).getFile();
            deleteResourceFile(f);
        }
    } else {
        handle(getTaskName() + " handles only filesystem resources");
    }
}

private void deleteResourceFile(File f) {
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