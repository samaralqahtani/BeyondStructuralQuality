protected final void addResources(FileSet fileset, Resource[] resources, ZipOutputStream zOut) throws IOException {
    ArchiveFileSet zfs = getArchiveFileSet(fileset);
    String prefix = getPrefix(zfs);
    String fullpath = getFullpath(zfs);

    validatePrefixAndFullpath(prefix, fullpath);
    validateFullpathAndResources(fullpath, resources);

    if (isPrefixNotEmpty(prefix)) {
        addParentDirsForPrefix(zfs, prefix, zOut);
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

        processResources(zfs, resources, fullpath, prefix, base, zOut, dealingWithFiles, zf);
    } finally {
        if (zf != null) {
            zf.close();
        }
    }
}

private ArchiveFileSet getArchiveFileSet(FileSet fileset) {
    if (fileset instanceof ArchiveFileSet) {
        return (ArchiveFileSet) fileset;
    }
    return null;
}

private String getPrefix(ArchiveFileSet zfs) {
    return zfs != null ? zfs.getPrefix(getProject()) : "";
}

private String getFullpath(ArchiveFileSet zfs) {
    return zfs != null ? zfs.getFullpath(getProject()) : "";
}

private void validatePrefixAndFullpath(String prefix, String fullpath) {
    if (prefix.length() > 0 && fullpath.length() > 0) {
        throw new BuildException("Both prefix and fullpath attributes must not be set on the same fileset.");
    }
}

private void validateFullpathAndResources(String fullpath, Resource[] resources) {
    if (resources.length != 1 && fullpath.length() > 0) {
        throw new BuildException("fullpath attribute may only be specified for filesets that specify a single file.");
    }
}

private boolean isPrefixNotEmpty(String prefix) {
    return prefix.length() > 0;
}

private void addParentDirsForPrefix(ArchiveFileSet zfs, String prefix, ZipOutputStream zOut) {
    if (!prefix.endsWith("/") && !prefix.endsWith("\\")) {
        prefix += "/";
    }
    addParentDirs(null, prefix, zOut, "", zfs != null ? zfs.getDirMode(getProject()) : ArchiveFileSet.DEFAULT_DIR_MODE);
}

private boolean isZfsNull(ArchiveFileSet zfs) {
    return zfs == null || zfs.getSrc(getProject()) == null;
}

private void processResources(ArchiveFileSet zfs, Resource[] resources, String fullpath, String prefix, File base, ZipOutputStream zOut, boolean dealingWithFiles, ZipFile zf) {
    for (Resource resource : resources) {
        String name = getResourceName(fullpath, resource);

        if ("".equals(name)) {
            continue;
        }

        if (resource.isDirectory()) {
            processDirectoryResource(zfs, resource, name, prefix, base, zOut, zf);
        } else {
            processFileResource(zfs, resource, name, prefix, base, zOut, dealingWithFiles, zf);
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
    return name.replace(File.separatorChar, '/');
}

private void processDirectoryResource(ArchiveFileSet zfs, Resource resource, String name, String prefix, File base, ZipOutputStream zOut, ZipFile zf) {
    if (doFilesonly) {
        return;
    }
    int thisDirMode = zfs != null && zfs.hasDirModeBeenSet() ? zfs.getDirMode(getProject()) : getUnixMode(resource, zf, ArchiveFileSet.DEFAULT_DIR_MODE);
    addDirectoryResource(resource, name, prefix, base, zOut, ArchiveFileSet.DEFAULT_DIR_MODE, thisDirMode);
}

private void processFileResource(ArchiveFileSet zfs, Resource resource, String name, String prefix, File base, ZipOutputStream zOut, boolean dealingWithFiles, ZipFile zf) {
    addParentDirs(base, name, zOut, prefix, zfs != null ? zfs.getDirMode(getProject()) : ArchiveFileSet.DEFAULT_DIR_MODE);

    if (dealingWithFiles) {
        File f = FILE_UTILS.resolveFile(base, resource.getName());
        zipFile(f, zOut, prefix + name, zfs != null ? zfs.getFileMode(getProject()) : ArchiveFileSet.DEFAULT_FILE_MODE);
    } else {
        int thisFileMode = zfs != null && zfs.hasFileModeBeenSet() ? zfs.getFileMode(getProject()) : getUnixMode(resource, zf, ArchiveFileSet.DEFAULT_FILE_MODE);
        addResource(resource, name, prefix, zOut, thisFileMode, zf, zfs == null ? null : zfs.getSrc(getProject()));
    }
}