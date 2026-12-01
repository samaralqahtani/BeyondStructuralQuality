public void execute() throws BuildException {
    validateAttributes();

    if (file != null) {
        handleSingleFileDeletion();
    }

    if (dir != null && !usedMatchingTask) {
        handleDirectoryDeletion();
    }

    Resources resourcesToDelete = prepareResourcesToDelete();

    try {
        deleteResources(resourcesToDelete);
    } catch (Exception e) {
        handle(e);
    }
}

private void validateAttributes() throws BuildException {
    if (usedMatchingTask) {
        log("DEPRECATED - Use of the implicit FileSet is deprecated. Use a nested fileset element instead.",
            quiet ? Project.MSG_VERBOSE : verbosity);
    }

    if (file == null && dir == null && filesets.isEmpty() && rcs == null) {
        throw new BuildException("At least one of the file or dir attributes, or a nested resource collection, must be set.");
    }

    if (quiet && failonerror) {
        throw new BuildException("quiet and failonerror cannot both be set to true", getLocation());
    }
}

private void handleSingleFileDeletion() {
    if (file.exists()) {
        if (file.isDirectory()) {
            log("Directory " + file.getAbsolutePath() + " cannot be removed using the file attribute. Use dir instead.",
                quiet ? Project.MSG_VERBOSE : verbosity);
        } else {
            deleteFile(file);
        }
    } else if (isDanglingSymlink(file)) {
        log("Trying to delete file " + file.getAbsolutePath() + " which looks like a broken symlink.",
            quiet ? Project.MSG_VERBOSE : verbosity);
        deleteFile(file);
    } else {
        log("Could not find file " + file.getAbsolutePath() + " to delete.", quiet ? Project.MSG_VERBOSE : verbosity);
    }
}

private void deleteFile(File file) {
    log("Deleting: " + file.getAbsolutePath());
    if (!delete(file)) {
        handle("Unable to delete file " + file.getAbsolutePath());
    }
}

private void handleDirectoryDeletion() {
    if (dir.exists() && dir.isDirectory()) {
        if (verbosity == Project.MSG_VERBOSE) {
            log("Deleting directory " + dir.getAbsolutePath());
        }
        removeDir(dir);
    } else if (isDanglingSymlink(dir)) {
        log("Trying to delete directory " + dir.getAbsolutePath() + " which looks like a broken symlink.",
            quiet ? Project.MSG_VERBOSE : verbosity);
        if (!delete(dir)) {
            handle("Unable to delete directory " + dir.getAbsolutePath());
        }
    }
}

private Resources prepareResourcesToDelete() {
    Resources resourcesToDelete = new Resources();
    resourcesToDelete.setProject(getProject());
    resourcesToDelete.setCache(true);

    Resources filesetDirs = new Resources();
    filesetDirs.setProject(getProject());
    filesetDirs.setCache(true);

    handleImplicitFileSet();

    for (int i = 0; i < filesets.size(); i++) {
        FileSet fs = (FileSet) filesets.get(i);
        prepareFileSetResources(fs, resourcesToDelete, filesetDirs);
    }

    resourcesToDelete.add(filesetDirs);

    if (rcs != null) {
        addResourceCollection(resourcesToDelete);
    }

    return resourcesToDelete;
}

private void handleImplicitFileSet() {
    if (usedMatchingTask && dir != null && dir.isDirectory()) {
        FileSet implicit = getImplicitFileSet();
        implicit.setProject(getProject());
        filesets.add(implicit);
    }
}

private void prepareFileSetResources(FileSet fs, Resources resourcesToDelete, Resources filesetDirs) {
    if (fs.getProject() == null) {
        log("Deleting fileset with no project specified; assuming executing project", Project.MSG_VERBOSE);
        fs = (FileSet) fs.clone();
        fs.setProject(getProject());
    }

    final File fsDir = fs.getDir();
    if (!fs.getErrorOnMissingDir() && (fsDir == null || !fsDir.exists())) {
        return;
    }

    if (fsDir == null) {
        throw new BuildException("File or Resource without directory or file specified");
    } else if (!fsDir.isDirectory()) {
        handle("Directory does not exist: " + fsDir);
    } else {
        DirectoryScanner ds = fs.getDirectoryScanner();
        final String[] files = ds.getIncludedFiles();
        addFilesToResources(resourcesToDelete, fsDir, files);
        if (includeEmpty) {
            filesetDirs.add(new ReverseDirs(getProject(), fsDir, ds.getIncludedDirectories()));
        }
        handleNotFollowedSymlinks(ds);
    }
}

private void addFilesToResources(Resources resourcesToDelete, final File fsDir, final String[] files) {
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

private void handleNotFollowedSymlinks(DirectoryScanner ds) {
    if (removeNotFollowedSymlinks) {
        String[] notFollowedSymlinks = ds.getNotFollowedSymlinks();
        if (notFollowedSymlinks.length > 0) {
            Arrays.sort(notFollowedSymlinks, ReverseDirs.REVERSE);
            for (int i = 0; i < notFollowedSymlinks.length; i++) {
                try {
                    SYMLINK_UTILS.deleteSymbolicLink(new File(notFollowedSymlinks[i]), this);
                } catch (java.io.IOException ex) {
                    handle(ex);
                }
            }
        }
    }
}

private void addResourceCollection(Resources resourcesToDelete) {
    Restrict exists = new Restrict();
    exists.add(EXISTS);
    exists.add(rcs);

    Sort sortedResources = new Sort();
    sortedResources.add(REVERSE_FILESYSTEM);
    sortedResources.add(exists);

    resourcesToDelete.add(sortedResources);
}

private void deleteResources(Resources resourcesToDelete) throws BuildException {
    if (resourcesToDelete.isFilesystemOnly()) {
        for (Iterator iter = resourcesToDelete.iterator(); iter.hasNext();) {
            Resource resource = (Resource) iter.next();
            File file = ((FileProvider) resource.as(FileProvider.class)).getFile();
            if (!file.exists()) {
                continue;
            }
            if (!file.isDirectory() || file.list().length == 0) {
                log("Deleting " + file, verbosity);
                if (!delete(file) && failonerror) {
                    handle("Unable to delete " + (file.isDirectory() ? "directory " : "file ") + file);
                }
            }
        }
    } else {
        handle(getTaskName() + " handles only filesystem resources");
    }
}