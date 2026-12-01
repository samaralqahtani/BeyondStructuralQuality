protected final void addResources(FileSet fileset, Resource[] resources, ZipOutputStream zOut) throws IOException {
    ArchiveFileSet zfs = getArchiveFileSet(fileset);
    String prefix = getPrefix(zfs);
    String fullpath = getFullpath(zfs);
    int dirMode = getDirMode(zfs);
    int fileMode = getFileMode(zfs);

    validatePrefixAndFullpath(prefix, fullpath);
    validateFullpathAndResources(fullpath, resources);

    if (isPrefixNotEmpty(prefix)) {
        addParentDirs(null, prefix, zOut, "", dirMode);
    }

    ZipFile zf = null;
    try {
        boolean dealingWithFiles = false;
        File base = null;

        if (isZfsNullOrSrcNull(zfs)) {
            dealingWithFiles = true;
            base = fileset.getDir(getProject());
        } else if (zfs instanceof ZipFileSet) {
            zf = new ZipFile(zfs.getSrc(getProject()), encoding);
        }

        processResources(resources, fullpath, prefix, zOut, dirMode, fileMode, dealingWithFiles, base, zf, zfs);
    } finally {
        if (zf != null) {
            zf.close();
        }
    }
}

private void processResources(Resource[] resources, String fullpath, String prefix, ZipOutputStream zOut, int dirMode, int fileMode, boolean dealingWithFiles, File base, ZipFile zf, ArchiveFileSet zfs) throws IOException {
    for (Resource resource : resources) {
        String name = getResourceName(fullpath, resource);

        if ("".equals(name)) {
            continue;
        }

        if (resource.isDirectory()) {
            processDirectoryResource(resource, name, prefix, base, zOut, dirMode, zfs);
        } else {
            processNonDirectoryResource(resource, name, prefix, zOut, fileMode, dealingWithFiles, base, zf, zfs);
        }
    }
}

private void processNonDirectoryResource(Resource resource, String name, String prefix, ZipOutputStream zOut, int fileMode, boolean dealingWithFiles, File base, ZipFile zf, ArchiveFileSet zfs) throws IOException {
    addParentDirs(base, name, zOut, prefix, fileMode);

    if (dealingWithFiles) {
        File f = FILE_UTILS.resolveFile(base, resource.getName());
        zipFile(f, zOut, prefix + name, fileMode);
    } else {
        int thisFileMode = zfs != null && zfs.hasFileModeBeenSet() ? fileMode : getUnixMode(resource, zf, fileMode);
        addResource(resource, name, prefix, zOut, thisFileMode, zf, zfs == null ? null : zfs.getSrc(getProject()));
    }
}

private void processDirectoryResource(Resource resource, String name, String prefix, File base, ZipOutputStream zOut, int dirMode, ArchiveFileSet zfs) throws IOException {
    if (doFilesonly) {
        return;
    }
    int thisDirMode = zfs != null && zfs.hasDirModeBeenSet() ? dirMode : getUnixMode(resource, zf, dirMode);
    addDirectoryResource(resource, name, prefix, base, zOut, dirMode, thisDirMode);
}

private String getResourceName(String fullpath, Resource resource) {
    String name;
    if (fullpath.length() > 0) {
        name = fullpath;
    } else {
        name = resource.getName();
    }
    return name.replace(File.separatorChar, '/');
}

private boolean isZfsNullOrSrcNull(ArchiveFileSet zfs) {
    return zfs == null || zfs.getSrc(getProject()) == null;
}

private boolean isPrefixNotEmpty(String prefix) {
    return prefix.length() > 0;
}

private void validateFullpathAndResources(String fullpath, Resource[] resources) {
    if (resources.length != 1 && fullpath.length() > 0) {
        throw new BuildException("fullpath attribute may only be specified for filesets that specify a single file.");
    }
}

private void validatePrefixAndFullpath(String prefix, String fullpath) {
    if (prefix.length() > 0 && fullpath.length() > 0) {
        throw new BuildException("Both prefix and fullpath attributes must not be set on the same fileset.");
    }
}

private int getFileMode(ArchiveFileSet zfs) {
    return zfs != null ? zfs.getFileMode(getProject()) : ArchiveFileSet.DEFAULT_FILE_MODE;
}

private int getDirMode(ArchiveFileSet zfs) {
    return zfs != null ? zfs.getDirMode(getProject()) : ArchiveFileSet.DEFAULT_DIR_MODE;
}

private String getFullpath(ArchiveFileSet zfs) {
    return zfs != null ? zfs.getFullpath(getProject()) : "";
}

private String getPrefix(ArchiveFileSet zfs) {
    String prefix = zfs != null ? zfs.getPrefix(getProject()) : "";
    if (prefix.length() > 0 && !prefix.endsWith("/") && !prefix.endsWith("\\")) {
        prefix += "/";
    }
    return prefix;
}

private ArchiveFileSet getArchiveFileSet(FileSet fileset) {
    return fileset instanceof ArchiveFileSet ? (ArchiveFileSet) fileset : null;
}