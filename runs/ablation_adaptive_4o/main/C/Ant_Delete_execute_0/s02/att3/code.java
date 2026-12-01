public void execute() throws BuildException {
    validateAttributes();
    deleteSingleFile();
    deleteDirectory();
    Resources resourcesToDelete = prepareResourcesToDelete();
    processResources(resourcesToDelete);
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

private void deleteSingleFile() {
    if (file == null) {
        return;
    }

    if (file.exists()) {
        handleExistingFile();
    } else if (isDanglingSymlink(file)) {
        handleDanglingSymlink(file, "file");
    } else {
        log("Could not find file " + file.getAbsolutePath() + " to delete.", quiet ? Project.MSG_VERBOSE : verbosity);
    }
}

private void handleExistingFile() {
    if (file.isDirectory()) {
        log("Directory " + file.getAbsolutePath() + " cannot be removed using the file attribute. Use dir instead.",
                quiet ? Project.MSG_VERBOSE : verbosity);
    } else {
        log("Deleting: " + file.getAbsolutePath());
        if (!delete(file)) {
            handle("Unable to delete file " + file.getAbsolutePath());
        }
    }
}

private void deleteDirectory() {
    if (dir == null || usedMatchingTask) {
        return;
    }

    if (dir.exists() && dir.isDirectory()) {
        log("Deleting directory " + dir.getAbsolutePath(), verbosity == Project.MSG_VERBOSE ? verbosity : Project.MSG_DEBUG);
        removeDir(dir);
    } else if (isDanglingSymlink(dir)) {
        handleDanglingSymlink(dir, "directory");
    }
}

private void handleDanglingSymlink(File fileOrDir, String type) {
    log("Trying to delete " + type + " " + fileOrDir.getAbsolutePath() + " which looks like a broken symlink.",
            quiet ? Project.MSG_VERBOSE : verbosity);
    if (!delete(fileOrDir)) {
        handle("Unable to delete " + type + " " + fileOrDir.getAbsolutePath());
    }
}

private Resources prepareResourcesToDelete() {
    Resources resourcesToDelete = new Resources();
    resourcesToDelete.setProject(getProject());
    resourcesToDelete.setCache(true);

    Resources filesetDirs = new Resources();
    filesetDirs.setProject(getProject());
    filesetDirs.setCache(true);

    FileSet implicit = addImplicitFileSetIfNeeded();
    processFileSets(resourcesToDelete, filesetDirs);

    resourcesToDelete.add(filesetDirs);
    addResourceCollection(resourcesToDelete);

    return resourcesToDelete;
}

private FileSet addImplicitFileSetIfNeeded() {
    if (usedMatchingTask && dir != null && dir.isDirectory()) {
        FileSet implicit = getImplicitFileSet();
        implicit.setProject(getProject());
        filesets.add(implicit);
        return implicit;
    }
    return null;
}

private void processFileSets(Resources resourcesToDelete, Resources filesetDirs) {
    for (int i = 0; i < filesets.size(); i++) {
        FileSet fs = (FileSet) filesets.get(i);
        fs = prepareFileSet(fs);
        processFileSet(fs, resourcesToDelete, filesetDirs);
    }
}

private FileSet prepareFileSet(FileSet fs) {
    if (fs.getProject() == null) {
        log("Deleting fileset with no project specified; assuming executing project", Project.MSG_VERBOSE);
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

    if (fsDir == null || !fsDir.isDirectory()) {
        handle("Directory does not exist: " + fsDir);
        return;
    }

    DirectoryScanner ds = fs.getDirectoryScanner();
    final String[] files = ds.getIncludedFiles();
    addFilesToResources(resourcesToDelete, fsDir, files);
    addDirectoriesToResources(filesetDirs, fsDir, ds.getIncludedDirectories());
    removeDanglingSymlinks(ds.getNotFollowedSymlinks());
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

private void addDirectoriesToResources(Resources filesetDirs, File fsDir, String[] directories) {
    if (includeEmpty) {
        filesetDirs.add(new ReverseDirs(getProject(), fsDir, directories));
    }
}

private void removeDanglingSymlinks(String[] notFollowedSymlinks) {
    if (!removeNotFollowedSymlinks || notFollowedSymlinks.length == 0) {
        return;
    }

    Arrays.sort(notFollowedSymlinks, ReverseDirs.REVERSE);
    for (int i = 0; i < notFollowedSymlinks.length; i++) {
        try {
            SYMLINK_UTILS.deleteSymbolicLink(new File(notFollowedSymlinks[i]), this);
        } catch (java.io.IOException ex) {
            handle(ex);
        }
    }
}

private void addResourceCollection(Resources resourcesToDelete) {
    if (rcs == null) {
        return;
    }

    Restrict exists = new Restrict();
    exists.add(EXISTS);
    exists.add(rcs);

    Sort sortedResources = new Sort();
    sortedResources.add(REVERSE_FILESYSTEM);
    sortedResources.add(exists);

    resourcesToDelete.add(sortedResources);
}

private void processResources(Resources resourcesToDelete) {
    try {
        if (resourcesToDelete.isFilesystemOnly()) {
            deleteResources(resourcesToDelete);
        } else {
            handle(getTaskName() + " handles only filesystem resources");
        }
    } catch (Exception e) {
        handle(e);
    }
}

private void deleteResources(Resources resourcesToDelete) {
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
}