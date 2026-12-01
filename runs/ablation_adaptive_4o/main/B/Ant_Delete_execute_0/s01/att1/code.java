public void execute() throws BuildException {
    validateInputs();
    deleteSingleFile();
    deleteDirectory();
    Resources resourcesToDelete = prepareResourcesToDelete();
    processResources(resourcesToDelete);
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

private void deleteSingleFile() {
    if (file == null) return;

    if (file.exists()) {
        if (file.isDirectory()) {
            log("Directory " + file.getAbsolutePath() + " cannot be removed using the file attribute. Use dir instead.",
                quiet ? Project.MSG_VERBOSE : verbosity);
        } else {
            log("Deleting: " + file.getAbsolutePath());
            if (!delete(file)) {
                handle("Unable to delete file " + file.getAbsolutePath());
            }
        }
    } else if (isDanglingSymlink(file)) {
        log("Trying to delete file " + file.getAbsolutePath() + " which looks like a broken symlink.",
            quiet ? Project.MSG_VERBOSE : verbosity);
        if (!delete(file)) {
            handle("Unable to delete file " + file.getAbsolutePath());
        }
    } else {
        log("Could not find file " + file.getAbsolutePath() + " to delete.",
            quiet ? Project.MSG_VERBOSE : verbosity);
    }
}

private void deleteDirectory() {
    if (dir == null || usedMatchingTask) return;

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
    for (Object obj : filesets) {
        FileSet fs = (FileSet) obj;
        if (fs.getProject() == null) {
            log("Deleting fileset with no project specified; assuming executing project", Project.MSG_VERBOSE);
            fs = (FileSet) fs.clone();
            fs.setProject(getProject());
        }

        File fsDir = fs.getDir();
        if (!fs.getErrorOnMissingDir() && (fsDir == null || !fsDir.exists())) {
            continue;
        }

        if (fsDir == null) {
            throw new BuildException("File or Resource without directory or file specified");
        } else if (!fsDir.isDirectory()) {
            handle("Directory does not exist: " + fsDir);
        } else {
            processDirectoryScanner(fs, fsDir, resourcesToDelete, filesetDirs);
        }
    }
}

private void processDirectoryScanner(FileSet fs, File fsDir, Resources resourcesToDelete, Resources filesetDirs) {
    DirectoryScanner ds = fs.getDirectoryScanner();
    String[] files = ds.getIncludedFiles();
    resourcesToDelete.add(createFileResourceCollection(fsDir, files));

    if (includeEmpty) {
        filesetDirs.add(new ReverseDirs(getProject(), fsDir, ds.getIncludedDirectories()));
    }

    if (removeNotFollowedSymlinks) {
        deleteNotFollowedSymlinks(ds.getNotFollowedSymlinks());
    }
}

private ResourceCollection createFileResourceCollection(File fsDir, String[] files) {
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

private void deleteNotFollowedSymlinks(String[] notFollowedSymlinks) {
    if (notFollowedSymlinks.length > 0) {
        Arrays.sort(notFollowedSymlinks, ReverseDirs.REVERSE);
        for (String link : notFollowedSymlinks) {
            try {
                SYMLINK_UTILS.deleteSymbolicLink(new File(link), this);
            } catch (java.io.IOException ex) {
                handle(ex);
            }
        }
    }
}

private void addResourceCollection(Resources resourcesToDelete) {
    if (rcs != null) {
        Restrict exists = new Restrict();
        exists.add(EXISTS);
        exists.add(rcs);

        Sort sortedResources = new Sort();
        sortedResources.add(REVERSE_FILESYSTEM);
        sortedResources.add(exists);

        resourcesToDelete.add(sortedResources);
    }
}

private void processResources(Resources resourcesToDelete) {
    try {
        if (resourcesToDelete.isFilesystemOnly()) {
            for (Iterator iter = resourcesToDelete.iterator(); iter.hasNext(); ) {
                Resource resource = (Resource) iter.next();
                File file = ((FileProvider) resource.as(FileProvider.class)).getFile();
                if (file.exists() && (file.isFile() || file.list().length == 0)) {
                    log("Deleting " + file, verbosity);
                    if (!delete(file) && failonerror) {
                        handle("Unable to delete " + (file.isDirectory() ? "directory " : "file ") + file);
                    }
                }
            }
        } else {
            handle(getTaskName() + " handles only filesystem resources");
        }
    } catch (Exception e) {
        handle(e);
    }
}