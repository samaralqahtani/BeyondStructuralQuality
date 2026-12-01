protected final void addResources(FileSet fileset, Resource[] resources,
                                  ZipOutputStream zOut) throws IOException {
    ArchiveFileSet archiveFileSet = getArchiveFileSet(fileset);
    String prefix = getPrefix(archiveFileSet);
    String fullpath = getFullpath(archiveFileSet);
    int dirMode = getDirMode(archiveFileSet);
    int fileMode = getFileMode(archiveFileSet);

    validatePathConfiguration(prefix, fullpath, resources.length);
    prefix = normalizePrefix(prefix);

    if (!prefix.isEmpty()) {
        addParentDirs(null, prefix, zOut, "", dirMode);
    }

    File source = archiveFileSet == null
        ? null : archiveFileSet.getSrc(getProject());
    boolean dealingWithFiles = source == null;
    File base = dealingWithFiles ? fileset.getDir(getProject()) : null;
    ZipFile zipFile = openZipFile(archiveFileSet, source);

    try {
        for (Resource resource : resources) {
            addResource(resource, fullpath, prefix, base, source, zipFile,
                        archiveFileSet, dealingWithFiles, dirMode, fileMode,
                        zOut);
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

private String getPrefix(ArchiveFileSet archiveFileSet) {
    return archiveFileSet == null
        ? "" : archiveFileSet.getPrefix(getProject());
}

private String getFullpath(ArchiveFileSet archiveFileSet) {
    return archiveFileSet == null
        ? "" : archiveFileSet.getFullpath(getProject());
}

private int getDirMode(ArchiveFileSet archiveFileSet) {
    return archiveFileSet == null
        ? ArchiveFileSet.DEFAULT_DIR_MODE
        : archiveFileSet.getDirMode(getProject());
}

private int getFileMode(ArchiveFileSet archiveFileSet) {
    return archiveFileSet == null
        ? ArchiveFileSet.DEFAULT_FILE_MODE
        : archiveFileSet.getFileMode(getProject());
}

private void validatePathConfiguration(String prefix, String fullpath,
                                       int resourceCount) {
    if (!prefix.isEmpty() && !fullpath.isEmpty()) {
        throw new BuildException(
            "Both prefix and fullpath attributes must not be set on the same fileset.");
    }

    if (!fullpath.isEmpty() && resourceCount != 1) {
        throw new BuildException(
            "fullpath attribute may only be specified for filesets that specify a single file.");
    }
}

private String normalizePrefix(String prefix) {
    if (prefix.isEmpty()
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

private void addResource(Resource resource, String fullpath, String prefix,
                         File base, File source, ZipFile zipFile,
                         ArchiveFileSet archiveFileSet,
                         boolean dealingWithFiles, int dirMode, int fileMode,
                         ZipOutputStream zOut) throws IOException {
    String name = getResourceName(resource, fullpath);
    if (name.isEmpty()) {
        return;
    }

    if (resource.isDirectory()) {
        addDirectory(resource, name, prefix, base, zipFile, archiveFileSet,
                     dirMode, zOut);
        return;
    }

    addFile(resource, name, prefix, base, source, zipFile, archiveFileSet,
            dealingWithFiles, dirMode, fileMode, zOut);
}

private String getResourceName(Resource resource, String fullpath) {
    String name = fullpath.isEmpty() ? resource.getName() : fullpath;
    return name.replace(File.separatorChar, '/');
}

private void addDirectory(Resource resource, String name, String prefix,
                          File base, ZipFile zipFile,
                          ArchiveFileSet archiveFileSet, int dirMode,
                          ZipOutputStream zOut) throws IOException {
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

private void addFile(Resource resource, String name, String prefix,
                     File base, File source, ZipFile zipFile,
                     ArchiveFileSet archiveFileSet, boolean dealingWithFiles,
                     int dirMode, int fileMode, ZipOutputStream zOut)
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