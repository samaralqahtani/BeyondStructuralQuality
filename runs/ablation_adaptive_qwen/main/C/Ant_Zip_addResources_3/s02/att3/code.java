protected final void addResources(FileSet fileset, Resource[] resources,
                                  ZipOutputStream zOut)
    throws IOException
{
    ArchiveFileSetInfo info = extractArchiveFileSetInfo(fileset);
    validatePrefixAndFullpath(info.prefix, info.fullpath, resources);
    
    if (info.prefix.length() > 0) {
        handlePrefixPath(info.prefix, zOut, info.dirMode);
    }

    ZipFile zf = null;
    try {
        ResourceProcessingContext context = setupResourceProcessingContext(fileset, info.zfs, info.encoding);
        
        for (int i = 0; i < resources.length; i++) {
            String resourceName = resolveResourceName(resources[i], info.fullpath);
            
            if (shouldSkipResource(resourceName)) {
                continue;
            }

            if (resources[i].isDirectory()) {
                handleDirectoryResource(resources[i], resourceName, info, context, zOut);
            } else {
                handleFileResource(resources[i], resourceName, info, context, zOut);
            }
        }
    } finally {
        closeZipFile(zf);
    }
}

private ArchiveFileSetInfo extractArchiveFileSetInfo(FileSet fileset) {
    String prefix = "";
    String fullpath = "";
    int dirMode = ArchiveFileSet.DEFAULT_DIR_MODE;
    int fileMode = ArchiveFileSet.DEFAULT_FILE_MODE;
    ArchiveFileSet zfs = null;
    
    if (fileset instanceof ArchiveFileSet) {
        zfs = (ArchiveFileSet) fileset;
        prefix = zfs.getPrefix(getProject());
        fullpath = zfs.getFullpath(getProject());
        dirMode = zfs.getDirMode(getProject());
        fileMode = zfs.getFileMode(getProject());
    }
    
    return new ArchiveFileSetInfo(prefix, fullpath, dirMode, fileMode, zfs, encoding);
}

private void validatePrefixAndFullpath(String prefix, String fullpath, Resource[] resources) {
    if (prefix.length() > 0 && fullpath.length() > 0) {
        throw new BuildException("Both prefix and fullpath attributes must"
                                 + " not be set on the same fileset.");
    }

    if (resources.length != 1 && fullpath.length() > 0) {
        throw new BuildException("fullpath attribute may only be specified"
                                 + " for filesets that specify a single"
                                 + " file.");
    }
}

private void handlePrefixPath(String prefix, ZipOutputStream zOut, int dirMode) 
    throws IOException {
    String normalizedPrefix = prefix;
    if (!normalizedPrefix.endsWith("/") && !normalizedPrefix.endsWith("\\")) {
        normalizedPrefix += "/";
    }
    addParentDirs(null, normalizedPrefix, zOut, "", dirMode);
}

private ResourceProcessingContext setupResourceProcessingContext(FileSet fileset, 
                                                                  ArchiveFileSet zfs, 
                                                                  String encoding) 
    throws IOException {
    boolean dealingWithFiles = false;
    File base = null;
    ZipFile zf = null;

    if (zfs == null || zfs.getSrc(getProject()) == null) {
        dealingWithFiles = true;
        base = fileset.getDir(getProject());
    } else if (zfs instanceof ZipFileSet) {
        zf = new ZipFile(zfs.getSrc(getProject()), encoding);
    }
    
    return new ResourceProcessingContext(dealingWithFiles, base, zf);
}

private String resolveResourceName(Resource resource, String fullpath) {
    String name;
    if (fullpath.length() > 0) {
        name = fullpath;
    } else {
        name = resource.getName();
    }
    return name.replace(File.separatorChar, '/');
}

private boolean shouldSkipResource(String resourceName) {
    return "".equals(resourceName);
}

private void handleDirectoryResource(Resource resource, String resourceName, 
                                     ArchiveFileSetInfo info, 
                                     ResourceProcessingContext context, 
                                     ZipOutputStream zOut) 
    throws IOException {
    if (doFilesonly) {
        return;
    }
    
    int thisDirMode = determineUnixMode(resource, info.zfs, context.zf, 
                                       info.dirMode, true);
    addDirectoryResource(resource, resourceName, info.prefix,
                         context.base, zOut, info.dirMode, thisDirMode);
}

private void handleFileResource(Resource resource, String resourceName, 
                                ArchiveFileSetInfo info, 
                                ResourceProcessingContext context, 
                                ZipOutputStream zOut) 
    throws IOException {
    addParentDirs(context.base, resourceName, zOut, info.prefix, info.dirMode);

    if (context.dealingWithFiles) {
        File f = FILE_UTILS.resolveFile(context.base, resource.getName());
        zipFile(f, zOut, info.prefix + resourceName, info.fileMode);
    } else {
        int thisFileMode = determineUnixMode(resource, info.zfs, context.zf, 
                                            info.fileMode, false);
        addResource(resource, resourceName, info.prefix, zOut, 
                   thisFileMode, context.zf,
                   info.zfs == null ? null : info.zfs.getSrc(getProject()));
    }
}

private int determineUnixMode(Resource resource, ArchiveFileSet zfs, ZipFile zf, 
                              int defaultMode, boolean isDirectory) {
    if (zfs != null) {
        if ((isDirectory && zfs.hasDirModeBeenSet()) || 
            (!isDirectory && zfs.hasFileModeBeenSet())) {
            return defaultMode;
        }
    }
    try {
        return getUnixMode(resource, zf, defaultMode);
    } catch (IOException e) {
        return defaultMode;
    }
}

private void closeZipFile(ZipFile zf) {
    if (zf != null) {
        try {
            zf.close();
        } catch (IOException e) {
            // Ignore cleanup exceptions
        }
    }
}

private static class ArchiveFileSetInfo {
    final String prefix;
    final String fullpath;
    final int dirMode;
    final int fileMode;
    final ArchiveFileSet zfs;
    final String encoding;
    
    ArchiveFileSetInfo(String prefix, String fullpath, int dirMode, 
                       int fileMode, ArchiveFileSet zfs, String encoding) {
        this.prefix = prefix;
        this.fullpath = fullpath;
        this.dirMode = dirMode;
        this.fileMode = fileMode;
        this.zfs = zfs;
        this.encoding = encoding;
    }
}

private static class ResourceProcessingContext {
    final boolean dealingWithFiles;
    final File base;
    final ZipFile zf;
    
    ResourceProcessingContext(boolean dealingWithFiles, File base, ZipFile zf) {
        this.dealingWithFiles = dealingWithFiles;
        this.base = base;
        this.zf = zf;
    }
}