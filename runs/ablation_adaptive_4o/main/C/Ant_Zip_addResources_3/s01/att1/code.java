protected final void addResources(FileSet fileset, Resource[] resources, ZipOutputStream zOut) throws IOException {
    ArchiveFileSet zfs = getArchiveFileSet(fileset);
    String prefix = getPrefix(zfs);
    String fullpath = getFullpath(zfs);
    int dirMode = getDirMode(zfs);
    int fileMode = getFileMode(zfs);

    validateAttributes(prefix, fullpath, resources);

    if (!prefix.isEmpty()) {
        prefix = ensureTrailingSlash(prefix);
        addParentDirs(null, prefix, zOut, "", dirMode);
    }

    try (ZipFile zf = getZipFile(zfs)) {
        File base = getBaseDirectory(fileset, zfs);
        boolean dealingWithFiles = (zf == null);

        for (Resource resource : resources) {
            processResource(resource, fullpath, prefix, base, zOut, dirMode, fileMode, zfs, zf, dealingWithFiles);
        }
    }
}

private ArchiveFileSet getArchiveFileSet(FileSet fileset) {
    return (fileset instanceof ArchiveFileSet) ? (ArchiveFileSet) fileset : null;
}

private String getPrefix(ArchiveFileSet zfs) {
    return (zfs != null) ? zfs.getPrefix(getProject()) : "";
}

private String getFullpath(ArchiveFileSet zfs) {
    return (zfs != null) ? zfs.getFullpath(getProject()) : "";
}

private int getDirMode(ArchiveFileSet zfs) {
    return (zfs != null) ? zfs.getDirMode(getProject()) : ArchiveFileSet.DEFAULT_DIR_MODE;
}

private int getFileMode(ArchiveFileSet zfs) {
    return (zfs != null) ? zfs.getFileMode(getProject()) : ArchiveFileSet.DEFAULT_FILE_MODE;
}

private void validateAttributes(String prefix, String fullpath, Resource[] resources) {
    if (!prefix.isEmpty() && !fullpath.isEmpty()) {
        throw new BuildException("Both prefix and fullpath attributes must not be set on the same fileset.");
    }
    if (resources.length != 1 && !fullpath.isEmpty()) {
        throw new BuildException("fullpath attribute may only be specified for filesets that specify a single file.");
    }
}

private String ensureTrailingSlash(String prefix) {
    return (!prefix.endsWith("/") && !prefix.endsWith("\\")) ? prefix + "/" : prefix;
}

private ZipFile getZipFile(ArchiveFileSet zfs) throws IOException {
    return (zfs != null && zfs.getSrc(getProject()) != null) ? new ZipFile(zfs.getSrc(getProject()), encoding) : null;
}

private File getBaseDirectory(FileSet fileset, ArchiveFileSet zfs) {
    return (zfs == null || zfs.getSrc(getProject()) == null) ? fileset.getDir(getProject()) : null;
}

private void processResource(Resource resource, String fullpath, String prefix, File base, ZipOutputStream zOut,
                             int dirMode, int fileMode, ArchiveFileSet zfs, ZipFile zf, boolean dealingWithFiles) throws IOException {
    String name = getResourceName(resource, fullpath);
    if (name.isEmpty()) {
        return;
    }

    if (resource.isDirectory()) {
        processDirectoryResource(resource, name, prefix, base, zOut, dirMode, zfs, zf);
    } else {
        processFileResource(resource, name, prefix, base, zOut, dirMode, fileMode, zfs, zf, dealingWithFiles);
    }
}

private String getResourceName(Resource resource, String fullpath) {
    return fullpath.isEmpty() ? resource.getName().replace(File.separatorChar, '/') : fullpath;
}

private void processDirectoryResource(Resource resource, String name, String prefix, File base, ZipOutputStream zOut,
                                      int dirMode, ArchiveFileSet zfs, ZipFile zf) throws IOException {
    if (doFilesonly) {
        return;
    }
    int thisDirMode = (zfs != null && zfs.hasDirModeBeenSet()) ? dirMode : getUnixMode(resource, zf, dirMode);
    addDirectoryResource(resource, name, prefix, base, zOut, dirMode, thisDirMode);
}

private void processFileResource(Resource resource, String name, String prefix, File base, ZipOutputStream zOut,
                                 int dirMode, int fileMode, ArchiveFileSet zfs, ZipFile zf, boolean dealingWithFiles) throws IOException {
    addParentDirs(base, name, zOut, prefix, dirMode);

    if (dealingWithFiles) {
        File file = FILE_UTILS.resolveFile(base, resource.getName());
        zipFile(file, zOut, prefix + name, fileMode);
    } else {
        int thisFileMode = (zfs != null && zfs.hasFileModeBeenSet()) ? fileMode : getUnixMode(resource, zf, fileMode);
        addResource(resource, name, prefix, zOut, thisFileMode, zf, (zfs != null) ? zfs.getSrc(getProject()) : null);
    }
}