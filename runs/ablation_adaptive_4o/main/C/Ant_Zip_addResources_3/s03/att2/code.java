protected final void addResources(FileSet fileset, Resource[] resources, ZipOutputStream zOut) throws IOException {
    ArchiveFileSet zfs = (fileset instanceof ArchiveFileSet) ? (ArchiveFileSet) fileset : null;
    String prefix = (zfs != null) ? zfs.getPrefix(getProject()) : "";
    String fullpath = (zfs != null) ? zfs.getFullpath(getProject()) : "";
    int dirMode = (zfs != null) ? zfs.getDirMode(getProject()) : ArchiveFileSet.DEFAULT_DIR_MODE;
    int fileMode = (zfs != null) ? zfs.getFileMode(getProject()) : ArchiveFileSet.DEFAULT_FILE_MODE;

    validateAttributes(prefix, fullpath, resources);

    if (!prefix.isEmpty()) {
        prefix = ensureTrailingSlash(prefix);
        addParentDirs(null, prefix, zOut, "", dirMode);
    }

    ZipFile zf = null;
    try {
        File base = (zfs == null || zfs.getSrc(getProject()) == null) ? fileset.getDir(getProject()) : null;
        boolean dealingWithFiles = (zfs == null || zfs.getSrc(getProject()) == null);

        if (zfs != null && zfs.getSrc(getProject()) != null) {
            zf = new ZipFile(zfs.getSrc(getProject()), encoding);
        }

        for (int i = 0; i < resources.length; i++) {
            processResource(resources[i], fullpath, prefix, base, zOut, dirMode, fileMode, zf, zfs, dealingWithFiles);
        }
    } finally {
        if (zf != null) {
            zf.close();
        }
    }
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

private void processResource(Resource resource, String fullpath, String prefix, File base, ZipOutputStream zOut,
                             int dirMode, int fileMode, ZipFile zf, ArchiveFileSet zfs, boolean dealingWithFiles) throws IOException {
    String name = (!fullpath.isEmpty()) ? fullpath : resource.getName().replace(File.separatorChar, '/');
    if (name.isEmpty()) {
        return;
    }

    if (resource.isDirectory()) {
        processDirectory(resource, name, prefix, base, zOut, dirMode, zf, zfs);
    } else {
        processFile(resource, name, prefix, base, zOut, dirMode, fileMode, zf, zfs, dealingWithFiles);
    }
}

private void processDirectory(Resource resource, String name, String prefix, File base, ZipOutputStream zOut,
                              int dirMode, ZipFile zf, ArchiveFileSet zfs) throws IOException {
    if (doFilesonly) {
        return;
    }
    int thisDirMode = (zfs != null && zfs.hasDirModeBeenSet()) ? dirMode : getUnixMode(resource, zf, dirMode);
    addDirectoryResource(resource, name, prefix, base, zOut, dirMode, thisDirMode);
}

private void processFile(Resource resource, String name, String prefix, File base, ZipOutputStream zOut,
                         int dirMode, int fileMode, ZipFile zf, ArchiveFileSet zfs, boolean dealingWithFiles) throws IOException {
    addParentDirs(base, name, zOut, prefix, dirMode);

    if (dealingWithFiles) {
        File file = FILE_UTILS.resolveFile(base, resource.getName());
        zipFile(file, zOut, prefix + name, fileMode);
    } else {
        int thisFileMode = (zfs != null && zfs.hasFileModeBeenSet()) ? fileMode : getUnixMode(resource, zf, fileMode);
        addResource(resource, name, prefix, zOut, thisFileMode, zf, (zfs == null) ? null : zfs.getSrc(getProject()));
    }
}