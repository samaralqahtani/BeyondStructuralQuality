protected final void addResources(FileSet fileset, Resource[] resources,
                                  ZipOutputStream zOut) throws IOException {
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

    prefix = normalizePrefix(prefix);
    if (prefix.length() > 0) {
        addParentDirs(null, prefix, zOut, "", dirMode);
    }

    File source = archiveFileSet == null
        ? null : archiveFileSet.getSrc(getProject());
    boolean dealingWithFiles = source == null;
    File base = dealingWithFiles ? fileset.getDir(getProject()) : null;
    ZipFile zipFile = openZipFile(archiveFileSet, source);

    try {
        for (int i = 0; i < resources.length; i++) {
            addResourceToArchive(resources[i], fullpath, prefix, base, source,
                                 dealingWithFiles, archiveFileSet, zipFile,
                                 zOut, dirMode, fileMode);
        }
    } finally {
        if (zipFile != null) {
            zipFile.close();
        }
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

private String normalizePrefix(String prefix) {
    if (prefix.length() == 0
        || prefix.endsWith("/")
        || prefix.endsWith("\\")) {
        return prefix;
    }
    return prefix + "/";
}

private ZipFile openZipFile(ArchiveFileSet archiveFileSet, File source)
    throws IOException {
    if (source != null && archiveFileSet instanceof ZipFileSet) {
        return new ZipFile(source, encoding);
    }
    return null;
}

private void addResourceToArchive(Resource resource, String fullpath,
                                  String prefix, File base, File source,
                                  boolean dealingWithFiles,
                                  ArchiveFileSet archiveFileSet,
                                  ZipFile zipFile, ZipOutputStream zOut,
                                  int dirMode, int fileMode)
    throws IOException {
    String name = getArchiveResourceName(resource, fullpath);
    if (name.length() == 0) {
        return;
    }

    if (resource.isDirectory()) {
        addDirectoryToArchive(resource, name, prefix, base, archiveFileSet,
                              zipFile, zOut, dirMode);
        return;
    }

    addFileToArchive(resource, name, prefix, base, source, dealingWithFiles,
                     archiveFileSet, zipFile, zOut, dirMode, fileMode);
}

private String getArchiveResourceName(Resource resource, String fullpath) {
    String name = fullpath.length() > 0 ? fullpath : resource.getName();
    return name.replace(File.separatorChar, '/');
}

private void addDirectoryToArchive(Resource resource, String name,
                                   String prefix, File base,
                                   ArchiveFileSet archiveFileSet,
                                   ZipFile zipFile, ZipOutputStream zOut,
                                   int dirMode) throws IOException {
    if (doFilesonly) {
        return;
    }

    int resourceMode = archiveFileSet != null
        && archiveFileSet.hasDirModeBeenSet()
        ? dirMode
        : getUnixMode(resource, zipFile, dirMode);

    addDirectoryResource(resource, name, prefix, base, zOut,
                         dirMode, resourceMode);
}

private void addFileToArchive(Resource resource, String name, String prefix,
                              File base, File source,
                              boolean dealingWithFiles,
                              ArchiveFileSet archiveFileSet, ZipFile zipFile,
                              ZipOutputStream zOut, int dirMode, int fileMode)
    throws IOException {
    addParentDirs(base, name, zOut, prefix, dirMode);

    if (dealingWithFiles) {
        File file = FILE_UTILS.resolveFile(base, resource.getName());
        zipFile(file, zOut, prefix + name, fileMode);
        return;
    }

    int resourceMode = archiveFileSet != null
        && archiveFileSet.hasFileModeBeenSet()
        ? fileMode
        : getUnixMode(resource, zipFile, fileMode);

    addResource(resource, name, prefix, zOut, resourceMode, zipFile, source);
}