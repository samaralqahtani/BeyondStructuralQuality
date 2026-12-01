public void execute() throws BuildException {
    logImplicitFileSetWarning();
    validateConfiguration();

    deleteConfiguredFile();
    deleteConfiguredDirectory();

    Resources resourcesToDelete = createResources();
    Resources filesetDirs = createResources();
    FileSet implicit = addImplicitFileSet();

    try {
        collectFileSetResources(resourcesToDelete, filesetDirs);
        resourcesToDelete.add(filesetDirs);
        addNestedResources(resourcesToDelete);
        deleteResources(resourcesToDelete);
    } finally {
        if (implicit != null) {
            filesets.remove(implicit);
        }
    }
}

private void logImplicitFileSetWarning() {
    if (usedMatchingTask) {
        log("DEPRECATED - Use of the implicit FileSet is deprecated.  "
            + "Use a nested fileset element instead.", messageLevel());
    }
}

private void validateConfiguration() {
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

private int messageLevel() {
    return quiet ? Project.MSG_VERBOSE : verbosity;
}

private void deleteConfiguredFile() {
    if (file == null) {
        return;
    }

    if (file.exists()) {
        deleteExistingConfiguredFile();
    } else if (isDanglingSymlink(file)) {
        deleteDanglingConfiguredFile();
    } else {
        log("Could not find file " + file.getAbsolutePath()
            + " to delete.", messageLevel());
    }
}

private void deleteExistingConfiguredFile() {
    if (file.isDirectory()) {
        log("Directory " + file.getAbsolutePath()
            + " cannot be removed using the file attribute.  "
            + "Use dir instead.", messageLevel());
        return;
    }

    log("Deleting: " + file.getAbsolutePath());
    if (!delete(file)) {
        handle("Unable to delete file " + file.getAbsolutePath());
    }
}

private void deleteDanglingConfiguredFile() {
    log("Trying to delete file " + file.getAbsolutePath()
        + " which looks like a broken symlink.", messageLevel());

    if (!delete(file)) {
        handle("Unable to delete file " + file.getAbsolutePath());
    }
}

private void deleteConfiguredDirectory() {
    if (dir == null || usedMatchingTask) {
        return;
    }

    if (dir.exists() && dir.isDirectory()) {
        if (verbosity == Project.MSG_VERBOSE) {
            log("Deleting directory " + dir.getAbsolutePath());
        }
        removeDir(dir);
    } else if (isDanglingSymlink(dir)) {
        deleteDanglingConfiguredDirectory();
    }
}

private void deleteDanglingConfiguredDirectory() {
    log("Trying to delete directory " + dir.getAbsolutePath()
        + " which looks like a broken symlink.", messageLevel());

    if (!delete(dir)) {
        handle("Unable to delete directory " + dir.getAbsolutePath());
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

    FileSet implicit = getImplicitFileSet();
    implicit.setProject(getProject());
    filesets.add(implicit);
    return implicit;
}

private void collectFileSetResources(Resources resourcesToDelete,
                                     Resources filesetDirs) {
    final int size = filesets.size();

    for (int i = 0; i < size; i++) {
        FileSet fileSet = prepareFileSet((FileSet) filesets.get(i));
        collectFileSetResources(fileSet, resourcesToDelete, filesetDirs);
    }
}

private FileSet prepareFileSet(FileSet fileSet) {
    if (fileSet.getProject() != null) {
        return fileSet;
    }

    log("Deleting fileset with no project specified;"
        + " assuming executing project", Project.MSG_VERBOSE);

    FileSet copy = (FileSet) fileSet.clone();
    copy.setProject(getProject());
    return copy;
}

private void collectFileSetResources(FileSet fileSet,
                                     Resources resourcesToDelete,
                                     Resources filesetDirs) {
    final File baseDirectory = fileSet.getDir();

    if (isIgnoredMissingDirectory(fileSet, baseDirectory)) {
        return;
    }

    validateFileSetDirectory(baseDirectory);

    DirectoryScanner scanner = fileSet.getDirectoryScanner();
    addIncludedFiles(resourcesToDelete, baseDirectory,
                     scanner.getIncludedFiles());

    if (includeEmpty) {
        filesetDirs.add(new ReverseDirs(getProject(), baseDirectory,
                        scanner.getIncludedDirectories()));
    }

    if (removeNotFollowedSymlinks) {
        deleteNotFollowedSymlinks(scanner);
    }
}

private boolean isIgnoredMissingDirectory(FileSet fileSet,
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

private void addIncludedFiles(Resources resourcesToDelete,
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
            return new FileResourceIterator(Delete.this.getProject(),
                                            baseDirectory,
                                            includedFiles);
        }
    });
}

private void deleteNotFollowedSymlinks(DirectoryScanner scanner) {
    String[] notFollowed = scanner.getNotFollowedSymlinks();
    if (notFollowed.length == 0) {
        return;
    }

    String[] links = new String[notFollowed.length];
    System.arraycopy(notFollowed, 0, links, 0, notFollowed.length);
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

        Iterator iterator = resourcesToDelete.iterator();
        while (iterator.hasNext()) {
            deleteResource((Resource) iterator.next());
        }
    } catch (Exception ex) {
        handle(ex);
    }
}

private void deleteResource(Resource resource) {
    FileProvider provider =
        (FileProvider) resource.as(FileProvider.class);
    File resourceFile = provider.getFile();

    if (!resourceFile.exists() || !canDeleteResource(resourceFile)) {
        return;
    }

    log("Deleting " + resourceFile, verbosity);

    if (!delete(resourceFile) && failonerror) {
        handle("Unable to delete "
               + (resourceFile.isDirectory() ? "directory " : "file ")
               + resourceFile);
    }
}

private boolean canDeleteResource(File resourceFile) {
    return !resourceFile.isDirectory()
        || resourceFile.list().length == 0;
}