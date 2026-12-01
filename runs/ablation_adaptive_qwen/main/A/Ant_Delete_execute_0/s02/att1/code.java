public void execute() throws BuildException {
    validateConfiguration();
    deleteSingleFile();
    deleteDirectory();
    deleteFileSetResources();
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

private void deleteDanglingSymlink(File target, String type) {
    log("Trying to delete " + type + " " + target.getAbsolutePath()
        + " which looks like a broken symlink.",
        quiet ? Project.MSG_VERBOSE : verbosity);
    if (!delete(target)) {
        handle("Unable to delete " + type + " " + target.getAbsolutePath());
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

private void deleteFileSetResources() {
    try {
        Resources resourcesToDelete = createResourcesToDelete();
        Resources filesetDirs = createFilesetDirs();
        
        processFileSets(resourcesToDelete, filesetDirs);
        
        if (rcs != null) {
            addResourceCollections(resourcesToDelete);
        }
        
        deleteCollectedResources(resourcesToDelete);
    } catch (Exception e) {
        handle(e);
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

private void processFileSets(Resources resourcesToDelete, Resources filesetDirs) {
    FileSet implicit = setupImplicitFileSet();
    
    try {
        for (int i = 0; i < filesets.size(); i++) {
            FileSet fs = getFileSet(i);
            processFileSet(fs, resourcesToDelete, filesetDirs);
        }
    } finally {
        cleanupImplicitFileSet(implicit);
    }
}

private FileSet setupImplicitFileSet() {
    FileSet implicit = null;
    if (usedMatchingTask && dir != null && dir.isDirectory()) {
        implicit = getImplicitFileSet();
        implicit.setProject(getProject());
        filesets.add(implicit);
    }
    return implicit;
}

private void cleanupImplicitFileSet(FileSet implicit) {
    if (implicit != null) {
        filesets.remove(implicit);
    }
}

private FileSet getFileSet(int index) {
    FileSet fs = (FileSet) filesets.get(index);
    if (fs.getProject() == null) {
        log("Deleting fileset with no project specified;"
            + " assuming executing project", Project.MSG_VERBOSE);
        fs = (FileSet) fs.clone();
        fs.setProject(getProject());
    }
    return fs;
}

private void processFileSet(FileSet fs, Resources resourcesToDelete, Resources filesetDirs) {
    final File fsDir = fs.getDir();
    if (!fs.getErrorOnMissingDir() && (fsDir == null || !fsDir.exists())) {
        return;
    }
    
    if (fsDir == null) {
        throw new BuildException(
                "File or Resource without directory or file specified");
    } else if (!fsDir.isDirectory()) {
        handle("Directory does not exist: " + fsDir);
    } else {
        DirectoryScanner ds = fs.getDirectoryScanner();
        final String[] files = ds.getIncludedFiles();
        
        addFileResources(resourcesToDelete, fsDir, files);
        
        if (includeEmpty) {
            addEmptyDirectories(filesetDirs, fsDir, ds);
        }

        if (removeNotFollowedSymlinks) {
            deleteNotFollowedSymlinks(ds);
        }
    }
}

private void addFileResources(Resources resourcesToDelete, final File fsDir, final String[] files) {
    resourcesToDelete.add(new ResourceCollection() {
        public boolean isFilesystemOnly() {
            return true;
        }
        public int size() {
            return files.length;
        }
        public Iterator iterator() {
            return new FileResourceIterator(getProject(), fsDir, files);
        }
    });
}

private void addEmptyDirectories(Resources filesetDirs, File fsDir, DirectoryScanner ds) {
    filesetDirs.add(new ReverseDirs(getProject(), fsDir,
                                    ds.getIncludedDirectories()));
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

private void addResourceCollections(Resources resourcesToDelete) {
    Restrict exists = new Restrict();
    exists.add(EXISTS);
    exists.add(rcs);
    Sort s = new Sort();
    s.add(REVERSE_FILESYSTEM);
    s.add(exists);
    resourcesToDelete.add(s);
}

private void deleteCollectedResources(Resources resourcesToDelete) throws Exception {
    if (resourcesToDelete.isFilesystemOnly()) {
        for (Iterator iter = resourcesToDelete.iterator(); iter.hasNext();) {
            deleteResource((Resource) iter.next());
        }
    } else {
         handle(getTaskName() + " handles only filesystem resources");
    }
}

private void deleteResource(Resource r) {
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