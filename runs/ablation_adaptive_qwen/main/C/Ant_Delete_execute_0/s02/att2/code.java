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

private void deleteSingleFile() throws BuildException {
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

private void deleteExistingFile() throws BuildException {
    log("Deleting: " + file.getAbsolutePath());
    if (!delete(file)) {
        handle("Unable to delete file " + file.getAbsolutePath());
    }
}

private void deleteDanglingSymlink(File target, String type) throws BuildException {
    log("Trying to delete " + type + " " + target.getAbsolutePath()
        + " which looks like a broken symlink.",
        quiet ? Project.MSG_VERBOSE : verbosity);
    if (!delete(target)) {
        handle("Unable to delete " + type + " " + target.getAbsolutePath());
    }
}

private void deleteDirectory() throws BuildException {
    if (dir != null && !usedMatchingTask) {
        if (dir.exists() && dir.isDirectory()) {
            deleteExistingDirectory();
        } else if (isDanglingSymlink(dir)) {
            deleteDanglingSymlink(dir, "directory");
        }
    }
}

private void deleteExistingDirectory() throws BuildException {
    if (verbosity == Project.MSG_VERBOSE) {
        log("Deleting directory " + dir.getAbsolutePath());
    }
    removeDir(dir);
}

private void deleteResourceCollections() throws BuildException {
    Resources resourcesToDelete = createResourcesToDelete();
    Resources filesetDirs = createFilesetDirectories();
    
    FileSet implicit = processImplicitFileset(filesetDirs);
    
    processFileSets(resourcesToDelete, filesetDirs);
    addResourceCollections(resourcesToDelete, filesetDirs);
    
    deleteResources(resourcesToDelete);
    
    cleanupImplicitFileset(implicit);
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

private FileSet processImplicitFileset(Resources filesetDirs) {
    FileSet implicit = null;
    if (usedMatchingTask && dir != null && dir.isDirectory()) {
        implicit = getImplicitFileSet();
        implicit.setProject(getProject());
        filesets.add(implicit);
    }
    return implicit;
}

private void processFileSets(Resources resourcesToDelete, Resources filesetDirs) throws BuildException {
    final int size = filesets.size();
    for (int i = 0; i < size; i++) {
        FileSet fs = (FileSet) filesets.get(i);
        fs = ensureFileSetHasProject(fs);
        
        final File fsDir = fs.getDir();
        if (shouldSkipFileSet(fs, fsDir)) {
            continue;
        }
        
        if (fsDir == null) {
            throw new BuildException(
                    "File or Resource without directory or file specified");
        } else if (!fsDir.isDirectory()) {
            handle("Directory does not exist: " + fsDir);
        } else {
            processValidFileSet(resourcesToDelete, filesetDirs, fs, fsDir);
        }
    }
}

private FileSet ensureFileSetHasProject(FileSet fs) {
    if (fs.getProject() == null) {
        log("Deleting fileset with no project specified;"
            + " assuming executing project", Project.MSG_VERBOSE);
        fs = (FileSet) fs.clone();
        fs.setProject(getProject());
    }
    return fs;
}

private boolean shouldSkipFileSet(FileSet fs, File fsDir) {
    return !fs.getErrorOnMissingDir() &&
           (fsDir == null || !fsDir.exists());
}

private void processValidFileSet(Resources resourcesToDelete, Resources filesetDirs, FileSet fs, File fsDir) {
    DirectoryScanner ds = fs.getDirectoryScanner();
    final String[] files = ds.getIncludedFiles();
    
    resourcesToDelete.add(createFileResourceCollection(fsDir, files));
    
    if (includeEmpty) {
        filesetDirs.add(new ReverseDirs(getProject(), fsDir,
                                        ds.getIncludedDirectories()));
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

private void addResourceCollections(Resources resourcesToDelete, Resources filesetDirs) {
    resourcesToDelete.add(filesetDirs);
    if (rcs != null) {
        addSortedResourceCollections(resourcesToDelete);
    }
}

private void addSortedResourceCollections(Resources resourcesToDelete) {
    Restrict exists = new Restrict();
    exists.add(EXISTS);
    exists.add(rcs);
    Sort s = new Sort();
    s.add(REVERSE_FILESYSTEM);
    s.add(exists);
    resourcesToDelete.add(s);
}

private void deleteResources(Resources resourcesToDelete) throws BuildException {
    try {
        if (resourcesToDelete.isFilesystemOnly()) {
            deleteFileSystemResources(resourcesToDelete);
        } else {
            handle(getTaskName() + " handles only filesystem resources");
        }
    } catch (Exception e) {
        handle(e);
    }
}

private void deleteFileSystemResources(Resources resourcesToDelete) throws BuildException {
    for (Iterator iter = resourcesToDelete.iterator(); iter.hasNext();) {
        Resource r = (Resource) iter.next();
        File f = ((FileProvider) r.as(FileProvider.class)).getFile();
        
        if (!f.exists()) {
            continue;
        }
        
        deleteResourceFile(f);
    }
}

private void deleteResourceFile(File f) throws BuildException {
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