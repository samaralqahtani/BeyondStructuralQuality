protected final void addResources(FileSet fileset, Resource[] resources,
                                  ZipOutputStream zOut)
    throws IOException {

    ArchiveFileSet archiveFileSet = getArchiveFileSet(fileset);
    String prefix = archiveFileSet == null
        ? "" : archiveFileSet.getPrefix(getProject());
    String fullpath = archiveFileSet == null
        ? "" : archiveFileSet.getFullpath(getProject());
    int dirMode = archiveFileSet == null
        ? ArchiveFileSet.DEFAULT_DIR_MODE
        : archiveFileSet.getDirMode(getProject());
    int fileMode = archiveFileSet == null
        ? ArchiveFileSet.DEFAULT_FILE_MODE
        : archiveFileSet.getFileMode(getProject());

    validatePathConfiguration(prefix, fullpath, resources.length);
    prefix = preparePrefix(prefix, zOut, dirMode);

    File source = archiveFileSet == null
        ? null : archiveFileSet.getSrc(getProject());
    boolean dealingWithFiles = source == null;
    File base = dealingWithFiles ? fileset.getDir(getProject()) : null;
    ZipFile zipFile = openZipFile(archiveFileSet, source);

    try {
        for (int i = 0; i < resources.length; i++) {
            addResourceEntry(resources[i], fullpath, prefix, base, source,
                             archiveFileSet, zipFile, dealingWithFiles,
                             dirMode, fileMode, zOut);
        }
    } finally {
        closeZipFile(zipFile);
    }
}

private ArchiveFileSet getArchiveFileSet(FileSet fileset) {
    return fileset instanceof ArchiveFileSet
        ? (ArchiveFileSet) fileset : null;
}

private void validatePathConfiguration(String prefix, String fullpath,
                                       int resourceCount) {
    if (prefix.length() > 0 && fullpath.length() > 0) {
        throw new BuildException(
            "Both prefix and fullpath attributes must not be set "
            + "on the same fileset.");
    }

    if (fullpath.length() > 0 && resourceCount != 1) {
        throw new BuildException(
            "fullpath attribute may only be specified for filesets "
            + "that specify a single file.");
    }
}

private String preparePrefix(String prefix, ZipOutputStream zOut, int dirMode)
    throws IOException {

    if (prefix.length() == 0) {
        return prefix;
    }

    if (!prefix.endsWith("/") && !prefix.endsWith("\\")) {
        prefix += "/";
    }

    addParentDirs(null, prefix, zOut, "", dirMode);
    return prefix;
}

private ZipFile openZipFile(ArchiveFileSet archiveFileSet, File source)
    throws IOException {

    if (source != null && archiveFileSet instanceof ZipFileSet) {
        return new ZipFile(source, encoding);
    }
    return null;
}

private void addResourceEntry(Resource resource, String fullpath,
                              String prefix, File base, File source,
                              ArchiveFileSet archiveFileSet, ZipFile zipFile,
                              boolean dealingWithFiles, int dirMode,
                              int fileMode, ZipOutputStream zOut)
    throws IOException {

    String name = getResourceName(resource, fullpath);
    if (name.length() == 0) {
        return;
    }

    if (resource.isDirectory()) {
        addDirectoryEntry(resource, name, prefix, base, archiveFileSet,
                          zipFile, dirMode, zOut);
        return;
    }

    addFileEntry(resource, name, prefix, base, source, archiveFileSet,
                 zipFile, dealingWithFiles, dirMode, fileMode, zOut);
}

private String getResourceName(Resource resource, String fullpath) {
    String name = fullpath.length() > 0 ? fullpath : resource.getName();
    return name.replace(File.separatorChar, '/');
}

private void addDirectoryEntry(Resource resource, String name, String prefix,
                               File base, ArchiveFileSet archiveFileSet,
                               ZipFile zipFile, int dirMode,
                               ZipOutputStream zOut)
    throws IOException {

    if (doFilesonly) {
        return;
    }

    int entryMode = archiveFileSet != null
        && archiveFileSet.hasDirModeBeenSet()
        ? dirMode
        : getUnixMode(resource, zipFile, dirMode);

    addDirectoryResource(resource, name, prefix, base, zOut,
                         dirMode, entryMode);
}

private void addFileEntry(Resource resource, String name, String prefix,
                          File base, File source,
                          ArchiveFileSet archiveFileSet, ZipFile zipFile,
                          boolean dealingWithFiles, int dirMode, int fileMode,
                          ZipOutputStream zOut)
    throws IOException {

    addParentDirs(base, name, zOut, prefix, dirMode);

    if (dealingWithFiles) {
        File file = FILE_UTILS.resolveFile(base, resource.getName());
        zipFile(file, zOut, prefix + name, fileMode);
        return;
    }

    int entryMode = archiveFileSet != null
        && archiveFileSet.hasFileModeBeenSet()
        ? fileMode
        : getUnixMode(resource, zipFile, fileMode);

    addResource(resource, name, prefix, zOut, entryMode, zipFile, source);
}

private void closeZipFile(ZipFile zipFile) throws IOException {
    if (zipFile != null) {
        zipFile.close();
    }
}