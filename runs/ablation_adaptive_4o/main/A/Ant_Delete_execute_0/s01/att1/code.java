public void execute() throws BuildException {
    validateInputs();

    if (file != null) {
        processSingleFile();
    }

    if (dir != null && !usedMatchingTask) {
        processDirectory();
    }

    Resources resourcesToDelete = prepareResourcesToDelete();

    try {
        deleteResources(resourcesToDelete);
    } catch (Exception e) {
        handle(e);
    } finally {
        cleanupImplicitFileSet();
    }
}

private void validateInputs() throws BuildException {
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

private void processSingleFile() {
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

private void processDirectory() {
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

    FileSet implicit = addImplicitFileSetIfNeeded();

    for (Object obj : filesets) {
        FileSet fs = (FileSet) obj;
        processFileSet(fs, resourcesToDelete, filesetDirs);
    }

    resourcesToDelete.add(filesetDirs);

    if (rcs != null) {
        addResourceCollection(resourcesToDelete);
    }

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

private void processFileSet(FileSet fs, Resources resourcesToDelete, Resources filesetDirs) {
    if (fs.getProject() == null) {
        log("Deleting fileset with no project specified; assuming executing project", Project.MSG_VERBOSE);
        fs = (FileSet) fs.clone();
        fs.setProject(getProject());
    }

    File fsDir = fs.getDir();
    if (!fs.getErrorOnMissingDir() && (fsDir == null || !fsDir.exists())) {
        return;
    }

    if (fsDir == null) {
        throw new BuildException("File or Resource without directory or file specified");
    } else if (!fsDir.isDirectory()) {
        handle("Directory does not exist: " + fsDir);
    } else {
        addFilesAndDirectories(fs, fsDir, resourcesToDelete, filesetDirs);
    }
}

private void addFilesAndDirectories(FileSet fs, File fsDir, Resources resourcesToDelete, Resources filesetDirs) {
    DirectoryScanner ds = fs.getDirectoryScanner();
    String[] files = ds.getIncludedFiles();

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

    if (includeEmpty) {
        filesetDirs.add(new ReverseDirs(getProject(), fsDir, ds.getIncludedDirectories()));
    }

    if (removeNotFollowedSymlinks) {
        deleteNotFollowedSymlinks(ds.getNotFollowedSymlinks());
    }
}

private void deleteNotFollowedSymlinks(String[] notFollowedSymlinks) {
    if (notFollowedSymlinks.length > 0) {
        Arrays.sort(notFollowedSymlinks, ReverseDirs.REVERSE);
        for (String link : notFollowedSymlinks) {
            try {
                SYMLINK_UTILS.deleteSymbolicLink(new File(link), this);
            } catch (IOException ex) {
                handle(ex);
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
        for (Iterator iter = resourcesToDelete.iterator(); iter.hasNext(); ) {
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

private void cleanupImplicitFileSet() {
    if (usedMatchingTask && dir != null && dir.isDirectory()) {
        filesets.remove(getImplicitFileSet());
    }
}