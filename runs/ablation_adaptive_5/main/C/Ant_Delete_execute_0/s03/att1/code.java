public void execute() throws BuildException {
    logImplicitFilesetDeprecation();
    validateConfiguration();

    deleteSpecifiedFile();
    deleteSpecifiedDirectory();

    Resources resourcesToDelete = createResources();
    Resources filesetDirs = createResources();
    FileSet implicit = addImplicitFileset();

    collectFilesetResources(resourcesToDelete, filesetDirs);
    resourcesToDelete.add(filesetDirs);
    addNestedResources(resourcesToDelete);

    try {
        deleteResources(resourcesToDelete);
    } catch (Exception e) {
        handle(e);
    } finally {
        removeImplicitFileset(implicit);
    }
}

private void logImplicitFilesetDeprecation() {
    if (usedMatchingTask) {
        log("DEPRECATED - Use of the implicit FileSet is deprecated.  "
            + "Use a nested fileset element instead.", getLogLevel());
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

private int getLogLevel() {
    return quiet ? Project.MSG_VERBOSE : verbosity;
}

private void deleteSpecifiedFile() {
    if (file == null) {
        return;
    }

    if (file.exists()) {
        if (file.isDirectory()) {
            log("Directory " + file.getAbsolutePath()
                + " cannot be removed using the file attribute.  "
                + "Use dir instead.", getLogLevel());
            return;
        }

        log("Deleting: " + file.getAbsolutePath());
        deleteOrHandle(file, "file");
        return;
    }

    if (isDanglingSymlink(file)) {
        log("Trying to delete file " + file.getAbsolutePath()
            + " which looks like a broken symlink.", getLogLevel());
        deleteOrHandle(file, "file");
    } else {
        log("Could not find file " + file.getAbsolutePath()
            + " to delete.", getLogLevel());
    }
}

private void deleteSpecifiedDirectory() {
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
            + " which looks like a broken symlink.", getLogLevel());
        deleteOrHandle(dir, "directory");
    }
}

private void deleteOrHandle(File target, String type) {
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

private FileSet addImplicitFileset() {
    if (!usedMatchingTask || dir == null || !dir.isDirectory()) {
        return null;
    }

    FileSet implicit = getImplicitFileSet();
    implicit.setProject(getProject());
    filesets.add(implicit);
    return implicit;
}

private void removeImplicitFileset(FileSet implicit) {
    if (implicit != null) {
        filesets.remove(implicit);
    }
}

private void collectFilesetResources(Resources resourcesToDelete,
                                     Resources filesetDirs) {
    final int size = filesets.size();
    for (int i = 0; i < size; i++) {
        FileSet fileset = prepareFileset((FileSet) filesets.get(i));
        collectFilesetResources(fileset, resourcesToDelete, filesetDirs);
    }
}

private FileSet prepareFileset(FileSet fileset) {
    if (fileset.getProject() != null) {
        return fileset;
    }

    log("Deleting fileset with no project specified;"
        + " assuming executing project", Project.MSG_VERBOSE);

    FileSet configuredFileset = (FileSet) fileset.clone();
    configuredFileset.setProject(getProject());
    return configuredFileset;
}

private void collectFilesetResources(FileSet fileset,
                                     Resources resourcesToDelete,
                                     Resources filesetDirs) {
    final File filesetDir = fileset.getDir();

    if (!fileset.getErrorOnMissingDir()
        && (filesetDir == null || !filesetDir.exists())) {
        return;
    }

    if (filesetDir == null) {
        throw new BuildException(
            "File or Resource without directory or file specified");
    }

    if (!filesetDir.isDirectory()) {
        handle("Directory does not exist: " + filesetDir);
        return;
    }

    DirectoryScanner scanner = fileset.getDirectoryScanner();
    addIncludedFiles(resourcesToDelete, filesetDir,
                     scanner.getIncludedFiles());

    if (includeEmpty) {
        filesetDirs.add(new ReverseDirs(
            getProject(), filesetDir, scanner.getIncludedDirectories()));
    }

    if (removeNotFollowedSymlinks) {
        removeNotFollowedSymlinks(scanner);
    }
}

private void addIncludedFiles(Resources resourcesToDelete,
                              final File baseDir,
                              final String[] files) {
    resourcesToDelete.add(new ResourceCollection() {
        public boolean isFilesystemOnly() {
            return true;
        }

        public int size() {
            return files.length;
        }

        public Iterator iterator() {
            return new FileResourceIterator(
                Delete.this.getProject(), baseDir, files);
        }
    });
}

private void removeNotFollowedSymlinks(DirectoryScanner scanner) {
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
        } catch (java.io.IOException e) {
            handle(e);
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
    if (!resourcesToDelete.isFilesystemOnly()) {
        handle(getTaskName() + " handles only filesystem resources");
        return;
    }

    for (Iterator iterator = resourcesToDelete.iterator();
         iterator.hasNext();) {
        Resource resource = (Resource) iterator.next();
        FileProvider provider =
            (FileProvider) resource.as(FileProvider.class);
        deleteResource(provider.getFile());
    }
}

private void deleteResource(File target) {
    if (!target.exists()) {
        return;
    }

    if (target.isDirectory() && target.list().length != 0) {
        return;
    }

    log("Deleting " + target, verbosity);
    if (!delete(target) && failonerror) {
        handle("Unable to delete "
               + (target.isDirectory() ? "directory " : "file ")
               + target);
    }
}