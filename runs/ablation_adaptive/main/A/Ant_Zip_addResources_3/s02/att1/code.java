protected final void addResources(FileSet fileset, Resource[] resources, ZipOutputStream zOut) throws IOException {
    ArchiveFileSet zfs = getArchiveFileSet(fileset);
    String prefix = getPrefix(zfs);
    String fullpath = getFullpath(zfs);

    validatePrefixAndFullpath(prefix, fullpath);
    validateResourcesAndFullpath(resources, fullpath);

    if (isPrefixNotEmpty(prefix)) {
        prefix = updatePrefix(prefix);
        addParentDirs(null, prefix, zOut, "", getDirMode(zfs));
    }

    ZipFile zf = null;
    try {
        boolean dealingWithFiles = false;
        File base = null;

        if (isZfsNull(zfs)) {
            dealingWithFiles = true;
            base = fileset.getDir(getProject());
        } else if (zfs instanceof ZipFileSet) {
            zf = new ZipFile(zfs.getSrc(getProject()), encoding);
        }

        processResources(resources, prefix, fullpath, zfs, zf, base, dealingWithFiles, zOut);
    } finally {
        if (zf != null) {
            zf.close();
        }
    }
}

private ArchiveFileSet getArchiveFileSet(FileSet fileset) {
    return fileset instanceof ArchiveFileSet ? (ArchiveFileSet) fileset : null;
}

private String getPrefix(ArchiveFileSet zfs) {
    return zfs != null ? zfs.getPrefix(getProject()) : "";
}

private String getFullpath(ArchiveFileSet zfs) {
    return zfs != null ? zfs.getFullpath(getProject()) : "";
}

private int getDirMode(ArchiveFileSet zfs) {
    return zfs != null ? zfs.getDirMode(getProject()) : ArchiveFileSet.DEFAULT_DIR_MODE;
}

private int getFileMode(ArchiveFileSet zfs) {
    return zfs != null ? zfs.getFileMode(getProject()) : ArchiveFileSet.DEFAULT_FILE_MODE;
}

private void validatePrefixAndFullpath(String prefix, String fullpath) {
    if (prefix.length() > 0 && fullpath.length() > 0) {
        throw new BuildException("Both prefix and fullpath attributes must not be set on the same fileset.");
    }
}

private void validateResourcesAndFullpath(Resource[] resources, String fullpath) {
    if (resources.length != 1 && fullpath.length() > 0) {
        throw new BuildException("fullpath attribute may only be specified for filesets that specify a single file.");
    }
}

private boolean isPrefixNotEmpty(String prefix) {
    return prefix.length() > 0;
}

private String updatePrefix(String prefix) {
    if (!prefix.endsWith("/") && !prefix.endsWith("\\")) {
        prefix += "/";
    }
    return prefix;
}

private boolean isZfsNull(ArchiveFileSet zfs) {
    return zfs == null || zfs.getSrc(getProject()) == null;
}

private void processResources(Resource[] resources, String prefix, String fullpath, ArchiveFileSet zfs, ZipFile zf, File base, boolean dealingWithFiles, ZipOutputStream zOut) throws IOException {
    for (Resource resource : resources) {
        String name = getName(resource, fullpath);
        if ("".equals(name)) {
            continue;
        }

        if (resource.isDirectory()) {
            processDirectoryResource(resource, name, prefix, base, zOut, zfs, zf);
        } else {
            processFileResource(resource, name, prefix, base, zOut, zfs, zf, dealingWithFiles);
        }
    }
}

private String getName(Resource resource, String fullpath) {
    String name = fullpath.length() > 0 ? fullpath : resource.getName();
    return name.replace(File.separatorChar, '/');
}

private void processDirectoryResource(Resource resource, String name, String prefix, File base, ZipOutputStream zOut, ArchiveFileSet zfs, ZipFile zf) throws IOException {
    if (doFilesonly) {
        return;
    }
    int thisDirMode = zfs != null && zfs.hasDirModeBeenSet() ? getDirMode(zfs) : getUnixMode(resource, zf, getDirMode(zfs));
    addDirectoryResource(resource, name, prefix, base, zOut, getDirMode(zfs), thisDirMode);
}

private void processFileResource(Resource resource, String name, String prefix, File base, ZipOutputStream zOut, ArchiveFileSet zfs, ZipFile zf, boolean dealingWithFiles) throws IOException {
    addParentDirs(base, name, zOut, prefix, getDirMode(zfs));

    if (dealingWithFiles) {
        File f = FILE_UTILS.resolveFile(base, resource.getName());
        zipFile(f, zOut, prefix + name, getFileMode(zfs));
    } else {
        int thisFileMode = zfs != null && zfs.hasFileModeBeenSet() ? getFileMode(zfs) : getUnixMode(resource, zf, getFileMode(zfs));
        addResource(resource, name, prefix, zOut, thisFileMode, zf, zfs == null ? null : zfs.getSrc(getProject()));
    }
}