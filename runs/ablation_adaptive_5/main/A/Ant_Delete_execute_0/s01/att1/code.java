public void execute() throws BuildException {
    logDeprecationWarning();
    validateConfiguration();
    deleteConfiguredFile();
    deleteConfiguredDirectory();

    Resources resourcesToDelete = createResources();
    Resources filesetDirectories = createResources();
    FileSet implicitFileSet = addImplicitFileSet();

    try {
        collectFileSetResources(resourcesToDelete, filesetDirectories);
        resourcesToDelete.add(filesetDirectories);
        addResourceCollections(resourcesToDelete);
        deleteResources(resourcesToDelete);
    } finally {
        removeImplicitFileSet(implicitFileSet);
    }
}

private void logDeprecationWarning() {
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

    String absolutePath = file.getAbsolutePath();

    if (file.exists()) {
        if (file.isDirectory()) {
            log("Directory " + absolutePath
                    + " cannot be removed using the file attribute.  "
                    + "Use dir instead.",
                    effectiveLogLevel());
            return;
        }

        log("Deleting: " + absolutePath);
        deleteOrHandle(file, "Unable to delete file " + absolutePath);
        return;
    }

    if (isDanglingSymlink(file)) {
        log("Trying to delete file " + absolutePath
                        + " which looks like a broken symlink.",
                effectiveLogLevel());
        deleteOrHandle(file, "Unable to delete file " + absolutePath);
        return;
    }

    log("Could not find file " + absolutePath + " to delete.",
            effectiveLogLevel());
}

private void deleteConfiguredDirectory() {
    if (dir == null || usedMatchingTask) {
        return;
    }

    String absolutePath = dir.getAbsolutePath();

    if (dir.exists() && dir.isDirectory()) {
        if (verbosity == Project.MSG_VERBOSE) {
            log("Deleting directory " + absolutePath);
        }
        removeDir(dir);
        return;
    }

    if (isDanglingSymlink(dir)) {
        log("Trying to delete directory " + absolutePath
                        + " which looks like a broken symlink.",
                effectiveLogLevel());
        deleteOrHandle(dir, "Unable to delete directory " + absolutePath);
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

    log("Deleting fileset with no project specified;"
            + " assuming executing project",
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

    if (isMissingDirectoryIgnored(fileSet, baseDirectory)) {
        return;
    }

    if (baseDirectory == null) {
        throw new BuildException(
                "File or Resource without directory or file specified");
    }

    if (!baseDirectory.isDirectory()) {
        handle("Directory does not exist: " + baseDirectory);
        return;
    }

    DirectoryScanner scanner = fileSet.getDirectoryScanner();
    addIncludedFiles(resourcesToDelete, baseDirectory,
            scanner.getIncludedFiles());
    addIncludedDirectories(filesetDirectories, baseDirectory, scanner);
    removeNotFollowedSymlinks(scanner);
}

private boolean isMissingDirectoryIgnored(
        FileSet fileSet,
        File baseDirectory) {

    return !fileSet.getErrorOnMissingDir()
            && (baseDirectory == null || !baseDirectory.exists());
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

private void removeNotFollowedSymlinks(DirectoryScanner scanner) {
    if (!removeNotFollowedSymlinks) {
        return;
    }

    String[] links = scanner.getNotFollowedSymlinks();
    if (links.length == 0) {
        return;
    }

    Arrays.sort(links, ReverseDirs.REVERSE);
    for (int i = 0; i < links.length; i++) {
        deleteSymbolicLink(links[i]);
    }
}

private void deleteSymbolicLink(String link) {
    try {
        SYMLINK_UTILS.deleteSymbolicLink(new File(link), this);
    } catch (java.io.IOException ex) {
        handle(ex);
    }
}

private void addResourceCollections(Resources resourcesToDelete) {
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

    if (!target.exists() || !canDeleteResource(target)) {
        return;
    }

    log("Deleting " + target, verbosity);

    if (!delete(target) && failonerror) {
        handle("Unable to delete "
                + (target.isDirectory() ? "directory " : "file ")
                + target);
    }
}

private boolean canDeleteResource(File target) {
    return !target.isDirectory() || target.list().length == 0;
}