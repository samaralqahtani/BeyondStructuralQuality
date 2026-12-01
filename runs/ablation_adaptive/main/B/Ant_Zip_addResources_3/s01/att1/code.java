protected final void addResources(FileSet fileset, Resource[] resources, ZipOutputStream zOut) throws IOException {
    ArchiveFileSet zfs = getArchiveFileSet(fileset);
    String prefix = getPrefix(zfs);
    String fullpath = getFullPath(zfs);
    int dirMode = getDirMode(zfs);
    int fileMode = getFileMode(zfs);

    validatePrefixAndFullPath(prefix, fullpath, resources);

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

private ArchiveFileSet getArchiveFileSet(FileSet fileset) {
    return fileset instanceof ArchiveFileSet ? (ArchiveFileSet) fileset : null;
}

private String getPrefix(ArchiveFileSet zfs) {
    return zfs != null ? zfs.getPrefix(getProject()) : "";
}

private String getFullPath(ArchiveFileSet zfs) {
    return zfs != null ? zfs.getFullpath(getProject()) : "";
}

private int getDirMode(ArchiveFileSet zfs) {
    return zfs != null ? zfs.getDirMode(getProject()) : ArchiveFileSet.DEFAULT_DIR_MODE;
}

private int getFileMode(ArchiveFileSet zfs) {
    return zfs != null ? zfs.getFileMode(getProject()) : ArchiveFileSet.DEFAULT_FILE_MODE;
}

private void validatePrefixAndFullPath(String prefix, String fullpath, Resource[] resources) {
    if (prefix.length() > 0 && fullpath.length() > 0) {
        throw new BuildException("Both prefix and fullpath attributes must not be set on the same fileset.");
    }

    if (resources.length != 1 && fullpath.length() > 0) {
        throw new BuildException("fullpath attribute may only be specified for filesets that specify a single file.");
    }
}

private boolean isPrefixNotEmpty(String prefix) {
    return prefix.length() > 0;
}

private boolean isZfsNullOrSrcNull(ArchiveFileSet zfs) {
    return zfs == null || zfs.getSrc(getProject()) == null;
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
            processFileResource(resource, name, prefix, zOut, fileMode, dealingWithFiles, base, zf, zfs);
        }
    }
}

private String getResourceName(String fullpath, Resource resource) {
    return fullpath.length() > 0 ? fullpath : resource.getName().replace(File.separatorChar, '/');
}

private void processDirectoryResource(Resource resource, String name, String prefix, File base, ZipOutputStream zOut, int dirMode, ArchiveFileSet zfs) throws IOException {
    if (!doFilesonly) {
        int thisDirMode = zfs != null && zfs.hasDirModeBeenSet() ? dirMode : getUnixMode(resource, null, dirMode);
        addDirectoryResource(resource, name, prefix, base, zOut, dirMode, thisDirMode);
    }
}

private void processFileResource(Resource resource, String name, String prefix, ZipOutputStream zOut, int fileMode, boolean dealingWithFiles, File base, ZipFile zf, ArchiveFileSet zfs) throws IOException {
    addParentDirs(base, name, zOut, prefix, ArchiveFileSet.DEFAULT_DIR_MODE);

    if (dealingWithFiles) {
        File f = FILE_UTILS.resolveFile(base, resource.getName());
        zipFile(f, zOut, prefix + name, fileMode);
    } else {
        int thisFileMode = zfs != null && zfs.hasFileModeBeenSet() ? fileMode : getUnixMode(resource, zf, fileMode);
        addResource(resource, name, prefix, zOut, thisFileMode, zf, zfs == null ? null : zfs.getSrc(getProject()));
    }
}