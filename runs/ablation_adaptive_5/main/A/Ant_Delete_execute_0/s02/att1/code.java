public void execute() throws BuildException {
    logImplicitFileSetDeprecation();
    validateConfiguration();

    deleteConfiguredFile();
    deleteConfiguredDirectory();

    Resources resourcesToDelete = createResources();
    Resources filesetDirectories = createResources();
    FileSet implicitFileSet = addImplicitFileSet();

    try {
        collectFileSetResources(resourcesToDelete, filesetDirectories);
        resourcesToDelete.add(filesetDirectories);
        addNestedResources(resourcesToDelete);
        deleteResources(resourcesToDelete);
    } finally {
        removeImplicitFileSet(implicitFileSet);
    }
}

private void logImplicitFileSetDeprecation() {
    if (usedMatchingTask) {
        log("DEPRECATED - Use of the implicit FileSet is deprecated.  "
                + "Use a nested fileset element instead.",
                effectiveLogLevel());
    }
}

private void validateConfiguration() {
    if (file == null && dir == null && filesets.size() == 0 && rcs == null) {
        throw new BuildException(
                "At least one of the file or dir attributes, "
                        + "or a nested resource collection, must be set.");
    }

    if (quiet && failonerror) {
        throw new BuildException(
                "quiet and failonerror cannot both be set to true",
                getLocation());
    }
}

private int effectiveLogLevel() {
    return quiet ? Project.MSG_VERBOSE : verbosity;
}

private void deleteConfiguredFile() {
    if (file == null) {
        return;
    }

    String path = file.getAbsolutePath();

    if (file.exists()) {
        if (file.isDirectory()) {
            log("Directory " + path
                    + " cannot be removed using the file attribute.  "
                    + "Use dir instead.",
                    effectiveLogLevel());
            return;
        }

        log("Deleting: " + path);
        deleteOrHandle(file, "Unable to delete file " + path);
        return;
    }

    if (isDanglingSymlink(file)) {
        log("Trying to delete file " + path
                + " which looks like a broken symlink.",
                effectiveLogLevel());
        deleteOrHandle(file, "Unable to delete file " + path);
        return;
    }

    log("Could not find file " + path + " to delete.", effectiveLogLevel());
}

private void deleteConfiguredDirectory() {
    if (dir == null || usedMatchingTask) {
        return;
    }

    String path = dir.getAbsolutePath();

    if (dir.exists() && dir.isDirectory()) {
        if (verbosity == Project.MSG_VERBOSE) {
            log("Deleting directory " + path);
        }
        removeDir(dir);
        return;
    }

    if (isDanglingSymlink(dir)) {
        log("Trying to delete directory " + path
                + " which looks like a broken symlink.",
                effectiveLogLevel());
        deleteOrHandle(dir, "Unable to delete directory " + path);
    }
}

private void deleteOrHandle(File target, String failureMessage) {
    if (!delete(target)) {
        handle(failureMessage);
    }
}

private Resources createResources() {
    Resources resources = new Resources();
    resources.setProject(getProject());
    resources.setCache(true);
    return resources;
}

private FileSet addImplicitFileSet() {
    if (!usedMatchingTask || dir == null || !dir.isDirectory()) {
        return null;
    }

    FileSet implicitFileSet = getImplicitFileSet();
    implicitFileSet.setProject(getProject());
    filesets.add(implicitFileSet);
    return implicitFileSet;
}

private void removeImplicitFileSet(FileSet implicitFileSet) {
    if (implicitFileSet != null) {
        filesets.remove(implicitFileSet);
    }
}

private void collectFileSetResources(
        Resources resourcesToDelete,
        Resources filesetDirectories) {

    final int size = filesets.size();
    for (int i = 0; i < size; i++) {
        FileSet fileSet = prepareFileSet((FileSet) filesets.get(i));
        collectFileSetResources(
                fileSet,
                resourcesToDelete,
                filesetDirectories);
    }
}

private FileSet prepareFileSet(FileSet fileSet) {
    if (fileSet.getProject() != null) {
        return fileSet;
    }

    log("Deleting fileset with no project specified; "
            + "assuming executing project",
            Project.MSG_VERBOSE);

    FileSet configuredFileSet = (FileSet) fileSet.clone();
    configuredFileSet.setProject(getProject());
    return configuredFileSet;
}

private void collectFileSetResources(
        FileSet fileSet,
        Resources resourcesToDelete,
        Resources filesetDirectories) {

    final File baseDirectory = fileSet.getDir();

    if (shouldIgnoreMissingDirectory(fileSet, baseDirectory)) {
        return;
    }

    validateFileSetDirectory(baseDirectory);

    DirectoryScanner scanner = fileSet.getDirectoryScanner();
    addIncludedFiles(resourcesToDelete, baseDirectory,
            scanner.getIncludedFiles());
    addIncludedDirectories(filesetDirectories, baseDirectory, scanner);
    deleteNotFollowedSymlinks(scanner);
}

private boolean shouldIgnoreMissingDirectory(
        FileSet fileSet,
        File baseDirectory) {

    return !fileSet.getErrorOnMissingDir()
            && (baseDirectory == null || !baseDirectory.exists());
}

private void validateFileSetDirectory(File baseDirectory) {
    if (baseDirectory == null) {
        throw new BuildException(
                "File or Resource without directory or file specified");
    }

    if (!baseDirectory.isDirectory()) {
        handle("Directory does not exist: " + baseDirectory);
    }
}

private void addIncludedFiles(
        Resources resourcesToDelete,
        final File baseDirectory,
        final String[] includedFiles) {

    resourcesToDelete.add(new ResourceCollection() {
        public boolean isFilesystemOnly() {
            return true;
        }

        public int size() {
            return includedFiles.length;
        }

        public Iterator iterator() {
            return new FileResourceIterator(
                    getProject(),
                    baseDirectory,
                    includedFiles);
        }
    });
}

private void addIncludedDirectories(
        Resources filesetDirectories,
        File baseDirectory,
        DirectoryScanner scanner) {

    if (includeEmpty) {
        filesetDirectories.add(
                new ReverseDirs(
                        getProject(),
                        baseDirectory,
                        scanner.getIncludedDirectories()));
    }
}

private void deleteNotFollowedSymlinks(DirectoryScanner scanner) {
    if (!removeNotFollowedSymlinks) {
        return;
    }

    String[] symlinks = scanner.getNotFollowedSymlinks();
    if (symlinks.length == 0) {
        return;
    }

    String[] sortedSymlinks = new String[symlinks.length];
    System.arraycopy(
            symlinks,
            0,
            sortedSymlinks,
            0,
            symlinks.length);
    Arrays.sort(sortedSymlinks, ReverseDirs.REVERSE);

    for (int i = 0; i < sortedSymlinks.length; i++) {
        deleteSymbolicLink(sortedSymlinks[i]);
    }
}

private void deleteSymbolicLink(String path) {
    try {
        SYMLINK_UTILS.deleteSymbolicLink(new File(path), this);
    } catch (java.io.IOException ex) {
        handle(ex);
    }
}

private void addNestedResources(Resources resourcesToDelete) {
    if (rcs == null) {
        return;
    }

    Restrict existingResources = new Restrict();
    existingResources.add(EXISTS);
    existingResources.add(rcs);

    Sort sortedResources = new Sort();
    sortedResources.add(REVERSE_FILESYSTEM);
    sortedResources.add(existingResources);

    resourcesToDelete.add(sortedResources);
}

private void deleteResources(Resources resourcesToDelete) {
    try {
        if (!resourcesToDelete.isFilesystemOnly()) {
            handle(getTaskName() + " handles only filesystem resources");
            return;
        }

        for (Iterator iterator = resourcesToDelete.iterator();
                iterator.hasNext();) {
            deleteResource((Resource) iterator.next());
        }
    } catch (Exception ex) {
        handle(ex);
    }
}

private void deleteResource(Resource resource) {
    FileProvider provider =
            (FileProvider) resource.as(FileProvider.class);
    File target = provider.getFile();

    if (!target.exists() || !isDeletable(target)) {
        return;
    }

    log("Deleting " + target, verbosity);

    if (!delete(target) && failonerror) {
        handle("Unable to delete "
                + (target.isDirectory() ? "directory " : "file ")
                + target);
    }
}

private boolean isDeletable(File target) {
    return !target.isDirectory() || target.list().length == 0;
}