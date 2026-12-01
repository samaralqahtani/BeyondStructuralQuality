public void execute() throws BuildException {
    logImplicitFileSetDeprecation();
    validateConfiguration();

    deleteFileAttribute();
    deleteDirectoryAttribute();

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

private void logImplicitFileSetDeprecation() {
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

private void deleteFileAttribute() {
    if (file == null) {
        return;
    }

    if (file.exists()) {
        if (file.isDirectory()) {
            log("Directory " + file.getAbsolutePath()
                + " cannot be removed using the file attribute.  "
                + "Use dir instead.", messageLevel());
        } else {
            log("Deleting: " + file.getAbsolutePath());
            deleteFile(file, "file");
        }
        return;
    }

    if (isDanglingSymlink(file)) {
        log("Trying to delete file " + file.getAbsolutePath()
            + " which looks like a broken symlink.", messageLevel());
        deleteFile(file, "file");
    } else {
        log("Could not find file " + file.getAbsolutePath()
            + " to delete.", messageLevel());
    }
}

private void deleteDirectoryAttribute() {
    if (dir == null || usedMatchingTask) {
        return;
    }

    if (dir.exists() && dir.isDirectory()) {
        if (verbosity == Project.MSG_VERBOSE) {
            log("Deleting directory " + dir.getAbsolutePath());
        }
        removeDir(dir);
        return;
    }

    if (isDanglingSymlink(dir)) {
        log("Trying to delete directory " + dir.getAbsolutePath()
            + " which looks like a broken symlink.", messageLevel());
        deleteFile(dir, "directory");
    }
}

private void deleteFile(File target, String type) {
    if (!delete(target)) {
        handle("Unable to delete " + type + " " + target.getAbsolutePath());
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
    int size = filesets.size();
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

    FileSet configuredFileSet = (FileSet) fileSet.clone();
    configuredFileSet.setProject(getProject());
    return configuredFileSet;
}

private void collectFileSetResources(FileSet fileSet,
                                     Resources resourcesToDelete,
                                     Resources filesetDirs) {
    final File baseDir = fileSet.getDir();

    if (!fileSet.getErrorOnMissingDir()
        && (baseDir == null || !baseDir.exists())) {
        return;
    }

    if (baseDir == null) {
        throw new BuildException(
            "File or Resource without directory or file specified");
    }

    if (!baseDir.isDirectory()) {
        handle("Directory does not exist: " + baseDir);
        return;
    }

    DirectoryScanner scanner = fileSet.getDirectoryScanner();
    addIncludedFiles(resourcesToDelete, baseDir,
                     scanner.getIncludedFiles());

    if (includeEmpty) {
        filesetDirs.add(new ReverseDirs(getProject(), baseDir,
                                        scanner.getIncludedDirectories()));
    }

    if (removeNotFollowedSymlinks) {
        deleteNotFollowedSymlinks(scanner);
    }
}

private void addIncludedFiles(Resources resourcesToDelete,
                              final File baseDir,
                              final String[] includedFiles) {
    final Project project = getProject();

    resourcesToDelete.add(new ResourceCollection() {
        public boolean isFilesystemOnly() {
            return true;
        }

        public int size() {
            return includedFiles.length;
        }

        public Iterator iterator() {
            return new FileResourceIterator(project, baseDir, includedFiles);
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
        try {
            SYMLINK_UTILS.deleteSymbolicLink(new File(links[i]), this);
        } catch (java.io.IOException ex) {
            handle(ex);
        }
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