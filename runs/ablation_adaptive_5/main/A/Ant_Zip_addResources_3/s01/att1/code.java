protected final void addResources(FileSet fileset, Resource[] resources,
                                  ZipOutputStream zOut) throws IOException {
    ArchiveFileSet archiveSet = getArchiveFileSet(fileset);
    String prefix = getPrefix(archiveSet);
    String fullpath = getFullpath(archiveSet);
    int dirMode = getDirMode(archiveSet);
    int fileMode = getFileMode(archiveSet);

    validatePathConfiguration(prefix, fullpath, resources.length);

    prefix = normalizePrefix(prefix);
    if (prefix.length() > 0) {
        addParentDirs(null, prefix, zOut, "", dirMode);
    }

    File source = archiveSet == null
        ? null : archiveSet.getSrc(getProject());
    boolean dealingWithFiles = source == null;
    File base = dealingWithFiles ? fileset.getDir(getProject()) : null;
    ZipFile zipFile = openZipFile(archiveSet, source);

    try {
        for (int i = 0; i < resources.length; i++) {
            addResource(resources[i], fullpath, prefix, base, source,
                        archiveSet, zipFile, dealingWithFiles,
                        dirMode, fileMode, zOut);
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

private String getPrefix(ArchiveFileSet archiveSet) {
    return archiveSet == null ? "" : archiveSet.getPrefix(getProject());
}

private String getFullpath(ArchiveFileSet archiveSet) {
    return archiveSet == null ? "" : archiveSet.getFullpath(getProject());
}

private int getDirMode(ArchiveFileSet archiveSet) {
    return archiveSet == null
        ? ArchiveFileSet.DEFAULT_DIR_MODE
        : archiveSet.getDirMode(getProject());
}

private int getFileMode(ArchiveFileSet archiveSet) {
    return archiveSet == null
        ? ArchiveFileSet.DEFAULT_FILE_MODE
        : archiveSet.getFileMode(getProject());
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

private ZipFile openZipFile(ArchiveFileSet archiveSet, File source)
    throws IOException {
    return archiveSet instanceof ZipFileSet && source != null
        ? new ZipFile(source, encoding)
        : null;
}

private void addResource(Resource resource, String fullpath, String prefix,
                         File base, File source, ArchiveFileSet archiveSet,
                         ZipFile zipFile, boolean dealingWithFiles,
                         int dirMode, int fileMode, ZipOutputStream zOut)
    throws IOException {
    String name = getResourceName(resource, fullpath);
    if (name.length() == 0) {
        return;
    }

    if (resource.isDirectory()) {
        addDirectory(resource, name, prefix, base, archiveSet,
                     zipFile, dirMode, zOut);
        return;
    }

    addFile(resource, name, prefix, base, source, archiveSet,
            zipFile, dealingWithFiles, dirMode, fileMode, zOut);
}

private String getResourceName(Resource resource, String fullpath) {
    String name = fullpath.length() > 0 ? fullpath : resource.getName();
    return name.replace(File.separatorChar, '/');
}

private void addDirectory(Resource resource, String name, String prefix,
                          File base, ArchiveFileSet archiveSet,
                          ZipFile zipFile, int dirMode, ZipOutputStream zOut)
    throws IOException {
    if (doFilesonly) {
        return;
    }

    int resourceMode = archiveSet != null
        && archiveSet.hasDirModeBeenSet()
        ? dirMode
        : getUnixMode(resource, zipFile, dirMode);

    addDirectoryResource(resource, name, prefix, base, zOut,
                         dirMode, resourceMode);
}

private void addFile(Resource resource, String name, String prefix,
                     File base, File source, ArchiveFileSet archiveSet,
                     ZipFile zipFile, boolean dealingWithFiles,
                     int dirMode, int fileMode, ZipOutputStream zOut)
    throws IOException {
    addParentDirs(base, name, zOut, prefix, dirMode);

    if (dealingWithFiles) {
        File file = FILE_UTILS.resolveFile(base, resource.getName());
        zipFile(file, zOut, prefix + name, fileMode);
        return;
    }

    int resourceMode = archiveSet != null
        && archiveSet.hasFileModeBeenSet()
        ? fileMode
        : getUnixMode(resource, zipFile, fileMode);

    addResource(resource, name, prefix, zOut, resourceMode,
                zipFile, source);
}