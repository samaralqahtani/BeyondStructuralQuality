protected final void addResources(FileSet fileset, Resource[] resources, ZipOutputStream zOut) throws IOException {
    ArchiveFileSet zfs = getArchiveFileSet(fileset);
    String prefix = getPrefix(zfs);
    String fullpath = getFullPath(zfs);
    validatePrefixAndFullPath(prefix, fullpath, resources);

    int dirMode = getDirMode(zfs);
    int fileMode = getFileMode(zfs);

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

        processResources(resources, fullpath, prefix, dirMode, fileMode, dealingWithFiles, base, zOut, zf, zfs);
    } finally {
        if (zf != null) {
            zf.close();
        }
    }
}

private void processResources(Resource[] resources, String fullpath, String prefix, int dirMode, int fileMode, boolean dealingWithFiles, File base, ZipOutputStream zOut, ZipFile zf, ArchiveFileSet zfs) throws IOException {
    for (Resource resource : resources) {
        String name = getResourceName(fullpath, resource);
        if ("".equals(name)) {
            continue;
        }

        if (resource.isDirectory()) {
            if (doFilesonly) {
                continue;
            }
            int thisDirMode = zfs != null && zfs.hasDirModeBeenSet() ? dirMode : getUnixMode(resource, zf, dirMode);
            addDirectoryResource(resource, name, prefix, base, zOut, dirMode, thisDirMode);
        } else {
            addParentDirs(base, name, zOut, prefix, dirMode);
            if (dealingWithFiles) {
                File f = FILE_UTILS.resolveFile(base, resource.getName());
                zipFile(f, zOut, prefix + name, fileMode);
            } else {
                int thisFileMode = zfs != null && zfs.hasFileModeBeenSet() ? fileMode : getUnixMode(resource, zf, fileMode);
                addResource(resource, name, prefix, zOut, thisFileMode, zf, zfs == null ? null : zfs.getSrc(getProject()));
            }
        }
    }
}

private String getResourceName(String fullpath, Resource resource) {
    String name;
    if (fullpath.length() > 0) {
        name = fullpath;
    } else {
        name = resource.getName();
    }
    name = name.replace(File.separatorChar, '/');
    return name;
}

private boolean isZfsNullOrSrcNull(ArchiveFileSet zfs) {
    return zfs == null || zfs.getSrc(getProject()) == null;
}

private int getFileMode(ArchiveFileSet zfs) {
    return zfs != null ? zfs.getFileMode(getProject()) : ArchiveFileSet.DEFAULT_FILE_MODE;
}

private int getDirMode(ArchiveFileSet zfs) {
    return zfs != null ? zfs.getDirMode(getProject()) : ArchiveFileSet.DEFAULT_DIR_MODE;
}

private String getFullPath(ArchiveFileSet zfs) {
    return zfs != null ? zfs.getFullpath(getProject()) : "";
}

private String getPrefix(ArchiveFileSet zfs) {
    String prefix = zfs != null ? zfs.getPrefix(getProject()) : "";
    if (isPrefixNotEmpty(prefix)) {
        prefix += "/";
    }
    return prefix;
}

private boolean isPrefixNotEmpty(String prefix) {
    return prefix.length() > 0;
}

private ArchiveFileSet getArchiveFileSet(FileSet fileset) {
    return fileset instanceof ArchiveFileSet ? (ArchiveFileSet) fileset : null;
}

private void validatePrefixAndFullPath(String prefix, String fullpath, Resource[] resources) {
    if (prefix.length() > 0 && fullpath.length() > 0) {
        throw new BuildException("Both prefix and fullpath attributes must not be set on the same fileset.");
    }

    if (resources.length != 1 && fullpath.length() > 0) {
        throw new BuildException("fullpath attribute may only be specified for filesets that specify a single file.");
    }
}