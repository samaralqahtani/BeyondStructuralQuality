protected final void addResources(FileSet fileset, Resource[] resources,
                                  ZipOutputStream zOut)
    throws IOException
{
    ArchiveFileSet zfs = getFileSetAsArchiveFileSet(fileset);
    validatePrefixAndFullpath(zfs);
    validateResourcesForFullpath(resources, zfs);
    
    String prefix = getPrefix(zfs);
    String fullpath = getFullpath(zfs);
    
    if (prefix.length() > 0) {
        prefix = normalizePrefix(prefix);
        addParentDirs(null, prefix, zOut, "", getDirMode(zfs));
    }

    ZipFile zf = null;
    try {
        ResourceProcessingContext context = createResourceProcessingContext(zfs, fileset);
        zf = context.zipFile;
        
        for (int i = 0; i < resources.length; i++) {
            processResource(resources[i], zOut, context, fullpath, prefix, zfs, zf);
        }
    } finally {
        closeZipFile(zf);
    }
}

private ArchiveFileSet getFileSetAsArchiveFileSet(FileSet fileset) {
    return (fileset instanceof ArchiveFileSet) ? (ArchiveFileSet) fileset : null;
}

private void validatePrefixAndFullpath(ArchiveFileSet zfs) {
    if (zfs != null && zfs.getPrefix(getProject()).length() > 0 && 
        zfs.getFullpath(getProject()).length() > 0) {
        throw new BuildException("Both prefix and fullpath attributes must" +
                                " not be set on the same fileset.");
    }
}

private void validateResourcesForFullpath(Resource[] resources, ArchiveFileSet zfs) {
    if (zfs != null && resources.length != 1 && 
        zfs.getFullpath(getProject()).length() > 0) {
        throw new BuildException("fullpath attribute may only be specified" +
                                " for filesets that specify a single file.");
    }
}

private String getPrefix(ArchiveFileSet zfs) {
    return (zfs != null) ? zfs.getPrefix(getProject()) : "";
}

private String getFullpath(ArchiveFileSet zfs) {
    return (zfs != null) ? zfs.getFullpath(getProject()) : "";
}

private String normalizePrefix(String prefix) {
    if (!prefix.endsWith("/") && !prefix.endsWith("\\")) {
        prefix += "/";
    }
    return prefix;
}

private int getDirMode(ArchiveFileSet zfs) {
    return (zfs != null) ? zfs.getDirMode(getProject()) : ArchiveFileSet.DEFAULT_DIR_MODE;
}

private int getFileMode(ArchiveFileSet zfs) {
    return (zfs != null) ? zfs.getFileMode(getProject()) : ArchiveFileSet.DEFAULT_FILE_MODE;
}

private class ResourceProcessingContext {
    boolean dealingWithFiles;
    File base;
    ZipFile zipFile;
    int dirMode;
    int fileMode;
    
    ResourceProcessingContext(boolean dealingWithFiles, File base, ZipFile zipFile, 
                              int dirMode, int fileMode) {
        this.dealingWithFiles = dealingWithFiles;
        this.base = base;
        this.zipFile = zipFile;
        this.dirMode = dirMode;
        this.fileMode = fileMode;
    }
}

private ResourceProcessingContext createResourceProcessingContext(ArchiveFileSet zfs, FileSet fileset) 
        throws IOException {
    boolean dealingWithFiles = false;
    File base = null;
    ZipFile zf = null;
    int dirMode = getDirMode(zfs);
    int fileMode = getFileMode(zfs);
    
    if (zfs == null || zfs.getSrc(getProject()) == null) {
        dealingWithFiles = true;
        base = fileset.getDir(getProject());
    } else if (zfs instanceof ZipFileSet) {
        zf = new ZipFile(zfs.getSrc(getProject()), encoding);
    }
    
    return new ResourceProcessingContext(dealingWithFiles, base, zf, dirMode, fileMode);
}

private void processResource(Resource resource, ZipOutputStream zOut, 
                             ResourceProcessingContext context,
                             String fullpath, String prefix, ArchiveFileSet zfs, ZipFile zf) 
        throws IOException {
    String name = getResourceName(resource, fullpath);
    
    if ("".equals(name)) {
        return;
    }
    
    if (resource.isDirectory()) {
        processDirectoryResource(resource, name, prefix, context, zOut, zfs, zf);
    } else {
        processFileResource(resource, name, prefix, context, zOut, zfs, zf);
    }
}

private String getResourceName(Resource resource, String fullpath) {
    String name = fullpath.length() > 0 ? fullpath : resource.getName();
    return name.replace(File.separatorChar, '/');
}

private void processDirectoryResource(Resource resource, String name, String prefix,
                                      ResourceProcessingContext context,
                                      ZipOutputStream zOut, ArchiveFileSet zfs, ZipFile zf) 
        throws IOException {
    if (doFilesonly) {
        return;
    }
    
    int thisDirMode = getUnixModeForResource(resource, zfs, zf, context.dirMode, true);
    addDirectoryResource(resource, name, prefix, context.base, zOut,
                         context.dirMode, thisDirMode);
}

private void processFileResource(Resource resource, String name, String prefix,
                                 ResourceProcessingContext context,
                                 ZipOutputStream zOut, ArchiveFileSet zfs, ZipFile zf) 
        throws IOException {
    addParentDirs(context.base, name, zOut, prefix, context.dirMode);
    
    if (context.dealingWithFiles) {
        File f = FILE_UTILS.resolveFile(context.base, resource.getName());
        zipFile(f, zOut, prefix + name, context.fileMode);
    } else {
        int thisFileMode = getUnixModeForResource(resource, zfs, zf, context.fileMode, false);
        addResource(resource, name, prefix, zOut, thisFileMode, zf,
                   (zfs == null) ? null : zfs.getSrc(getProject()));
    }
}

private int getUnixModeForResource(Resource resource, ArchiveFileSet zfs, ZipFile zf, 
                                  int defaultMode, boolean isDirectory) 
        throws IOException {
    if (zfs != null && ((isDirectory && zfs.hasDirModeBeenSet()) || 
                       (!isDirectory && zfs.hasFileModeBeenSet()))) {
        return defaultMode;
    }
    return getUnixMode(resource, zf, defaultMode);
}

private void closeZipFile(ZipFile zf) throws IOException {
    if (zf != null) {
        zf.close();
    }
}