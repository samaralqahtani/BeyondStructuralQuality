public void execute() throws BuildException {
    logImplicitFilesetDeprecation();
    validateConfiguration();

    deleteFileAttribute();
    deleteDirectoryAttribute();

    FileSet implicit = addImplicitFileset();
    try {
        Resources resourcesToDelete = createResourcesToDelete();
        deleteResources(resourcesToDelete);
    } finally {
        if (implicit != null) {
            filesets.remove(implicit);
        }
    }
}

private void logImplicitFilesetDeprecation() {
    if (usedMatchingTask) {
        log("DEPRECATED - Use of the implicit FileSet is deprecated.  "
            + "Use a nested fileset element instead.", messageLevel());
    }
}

private int messageLevel() {
    return quiet ? Project.MSG_VERBOSE : verbosity;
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

private void deleteFileAttribute() {
    if (file == null) {
        return;
    }

    if (file.exists()) {
        if (file.isDirectory()) {
            log("Directory " + file.getAbsolutePath()
                + " cannot be removed using the file attribute.  "
                + "Use dir instead.", messageLevel());
            return;
        }

        log("Deleting: " + file.getAbsolutePath());
        deleteOrHandle(file, "file");
        return;
    }

    if (isDanglingSymlink(file)) {
        log("Trying to delete file " + file.getAbsolutePath()
            + " which looks like a broken symlink.", messageLevel());
        deleteOrHandle(file, "file");
        return;
    }

    log("Could not find file " + file.getAbsolutePath()
        + " to delete.", messageLevel());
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
        deleteOrHandle(dir, "directory");
    }
}

private void deleteOrHandle(File target, String type) {
    if (!delete(target)) {
        handle("Unable to delete " + type + " " + target.getAbsolutePath());
    }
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

private Resources createResourcesToDelete() {
    Resources resourcesToDelete = createCachedResources();
    Resources filesetDirs = createCachedResources();

    collectFilesetResources(resourcesToDelete, filesetDirs);
    resourcesToDelete.add(filesetDirs);
    addNestedResources(resourcesToDelete);

    return resourcesToDelete;
}

private Resources createCachedResources() {
    Resources resources = new Resources();
    resources.setProject(getProject());
    resources.setCache(true);
    return resources;
}

private void collectFilesetResources(Resources files, Resources directories) {
    final int size = filesets.size();
    for (int i = 0; i < size; i++) {
        FileSet fileset = prepareFileset((FileSet) filesets.get(i));
        collectFilesetResources(fileset, files, directories);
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

private void collectFilesetResources(FileSet fileset, Resources files,
                                    Resources directories) {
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
    addIncludedFiles(files, filesetDir, scanner.getIncludedFiles());

    if (includeEmpty) {
        directories.add(new ReverseDirs(getProject(), filesetDir,
                                        scanner.getIncludedDirectories()));
    }

    if (removeNotFollowedSymlinks) {
        deleteNotFollowedSymlinks(scanner.getNotFollowedSymlinks());
    }
}

private void addIncludedFiles(Resources resources, final File baseDir,
                              final String[] includedFiles) {
    resources.add(new ResourceCollection() {
        public boolean isFilesystemOnly() {
            return true;
        }

        public int size() {
            return includedFiles.length;
        }

        public Iterator iterator() {
            return new FileResourceIterator(Delete.this.getProject(),
                                            baseDir, includedFiles);
        }
    });
}

private void deleteNotFollowedSymlinks(String[] symlinks) {
    if (symlinks.length == 0) {
        return;
    }

    String[] sortedLinks = new String[symlinks.length];
    System.arraycopy(symlinks, 0, sortedLinks, 0, symlinks.length);
    Arrays.sort(sortedLinks, ReverseDirs.REVERSE);

    for (int i = 0; i < sortedLinks.length; i++) {
        try {
            SYMLINK_UTILS.deleteSymbolicLink(new File(sortedLinks[i]), this);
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

        for (Iterator iter = resourcesToDelete.iterator(); iter.hasNext();) {
            deleteResource((Resource) iter.next());
        }
    } catch (Exception ex) {
        handle(ex);
    }
}

private void deleteResource(Resource resource) {
    FileProvider provider =
        (FileProvider) resource.as(FileProvider.class);
    File target = provider.getFile();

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