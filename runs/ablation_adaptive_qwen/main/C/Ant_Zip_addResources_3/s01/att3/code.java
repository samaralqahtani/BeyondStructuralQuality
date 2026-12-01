protected final void addResources(FileSet fileset, Resource[] resources,
                                  ZipOutputStream zOut)
    throws IOException
{
    ArchiveFileSet zfs = getArchiveFileSet(fileset);
    String prefix = getPrefix(zfs);
    String fullpath = getFullpath(zfs);
    
    validatePrefixAndFullpath(prefix, fullpath);
    validateFullpathForResourceCount(fullpath, resources);
    
    if (prefix.length() > 0) {
        prefix = normalizePrefix(prefix);
        addParentDirs(null, prefix, zOut, "", getDirMode(zfs));
    }

    processResources(fileset, resources, zOut, zfs, prefix, fullpath);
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
        throw new BuildException("Both prefix and fullpath attributes must"
                                 + " not be set on the same fileset.");
    }
}

private void validateFullpathForResourceCount(String fullpath, Resource[] resources) {
    if (resources.length != 1 && fullpath.length() > 0) {
        throw new BuildException("fullpath attribute may only be specified"
                                 + " for filesets that specify a single"
                                 + " file.");
    }
}

private String normalizePrefix(String prefix) {
    if (!prefix.endsWith("/") && !prefix.endsWith("\\")) {
        prefix += "/";
    }
    return prefix;
}

private void processResources(FileSet fileset, Resource[] resources, 
                              ZipOutputStream zOut, ArchiveFileSet zfs,
                              String prefix, String fullpath) 
    throws IOException {
    
    ZipFile zf = null;
    try {
        boolean dealingWithFiles = shouldDealWithFiles(zfs);
        File base = getBaseFile(fileset, zfs);
        
        if (shouldCreateZipFile(zfs)) {
            zf = new ZipFile(zfs.getSrc(getProject()), encoding);
        }

        for (int i = 0; i < resources.length; i++) {
            String name = getResourceName(resources[i], fullpath);
            name = normalizeResourceName(name);

            if ("".equals(name)) {
                continue;
            }

            if (resources[i].isDirectory()) {
                processDirectoryResource(resources[i], name, prefix, base, zOut, zfs, zf);
            } else {
                processFileResource(resources[i], name, prefix, base, zOut, zfs, zf, dealingWithFiles);
            }
        }
    } finally {
        closeZipFile(zf);
    }
}

private boolean shouldDealWithFiles(ArchiveFileSet zfs) {
    return zfs == null || zfs.getSrc(getProject()) == null;
}

private File getBaseFile(FileSet fileset, ArchiveFileSet zfs) {
    return zfs == null || zfs.getSrc(getProject()) == null ? fileset.getDir(getProject()) : null;
}

private boolean shouldCreateZipFile(ArchiveFileSet zfs) {
    return zfs != null && zfs.getSrc(getProject()) != null && zfs instanceof ZipFileSet;
}

private String getResourceName(Resource resource, String fullpath) {
    return fullpath.length() > 0 ? fullpath : resource.getName();
}

private String normalizeResourceName(String name) {
    return name.replace(File.separatorChar, '/');
}

private void processDirectoryResource(Resource resource, String name, String prefix,
                                     File base, ZipOutputStream zOut, ArchiveFileSet zfs,
                                     ZipFile zf) throws IOException {
    if (doFilesonly) {
        return;
    }
    
    int dirMode = getDirMode(zfs);
    int thisDirMode = zfs != null && zfs.hasDirModeBeenSet()
        ? dirMode : getUnixMode(resource, zf, dirMode);
    
    addDirectoryResource(resource, name, prefix, base, zOut, dirMode, thisDirMode);
}

private void processFileResource(Resource resource, String name, String prefix,
                                File base, ZipOutputStream zOut, ArchiveFileSet zfs,
                                ZipFile zf, boolean dealingWithFiles) throws IOException {
    
    addParentDirs(base, name, zOut, prefix, getDirMode(zfs));

    if (dealingWithFiles) {
        File f = FILE_UTILS.resolveFile(base, resource.getName());
        zipFile(f, zOut, prefix + name, getFileMode(zfs));
    } else {
        int thisFileMode = zfs != null && zfs.hasFileModeBeenSet()
            ? getFileMode(zfs) : getUnixMode(resource, zf, getFileMode(zfs));
        
        File srcFile = zfs == null ? null : zfs.getSrc(getProject());
        addResource(resource, name, prefix, zOut, thisFileMode, zf, srcFile);
    }
}

private void closeZipFile(ZipFile zf) throws IOException {
    if (zf != null) {
        zf.close();
    }
}