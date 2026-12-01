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
        ResourceProcessingContext context = createContext(fileset, info, zOut);
        zf = context.zipFile;
        
        for (int i = 0; i < resources.length; i++) {
            String resourceName = prepareResourceName(resources[i], info.fullpath);
            if (shouldSkipResource(resourceName)) {
                continue;
            }

            if (resources[i].isDirectory()) {
                handleDirectoryResource(resources[i], resourceName, info, context);
            } else {
                handleFileResource(resources[i], resourceName, info, context);
            }
        }
    } finally {
        closeZipFile(zf);
    }
}

private ArchiveFileSetInfo extractArchiveFileSetInfo(FileSet fileset) {
    ArchiveFileSetInfo info = new ArchiveFileSetInfo();
    
    if (fileset instanceof ArchiveFileSet) {
        ArchiveFileSet zfs = (ArchiveFileSet) fileset;
        info.prefix = zfs.getPrefix(getProject());
        info.fullpath = zfs.getFullpath(getProject());
        info.dirMode = zfs.getDirMode(getProject());
        info.fileMode = zfs.getFileMode(getProject());
        info.zfs = zfs;
    }
    
    return info;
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
    if (!prefix.endsWith("/") && !prefix.endsWith("\\")) {
        prefix += "/";
    }
    addParentDirs(null, prefix, zOut, "", dirMode);
}

private ResourceProcessingContext createContext(FileSet fileset, 
                                               ArchiveFileSetInfo info, 
                                               ZipOutputStream zOut) 
    throws IOException {
    ResourceProcessingContext context = new ResourceProcessingContext();
    context.zOut = zOut;
    context.base = fileset.getDir(getProject());
    context.dealingWithFiles = (info.zfs == null || info.zfs.getSrc(getProject()) == null);
    
    if (!context.dealingWithFiles && info.zfs instanceof ZipFileSet) {
        context.zipFile = new ZipFile(info.zfs.getSrc(getProject()), encoding);
    }
    
    return context;
}

private String prepareResourceName(Resource resource, String fullpath) {
    String name = fullpath.length() > 0 ? fullpath : resource.getName();
    return name.replace(File.separatorChar, '/');
}

private boolean shouldSkipResource(String resourceName) {
    return "".equals(resourceName);
}

private void handleDirectoryResource(Resource resource, String name, 
                                   ArchiveFileSetInfo info, 
                                   ResourceProcessingContext context) 
    throws IOException {
    if (doFilesonly) {
        return;
    }
    
    int thisDirMode = info.zfs != null && info.zfs.hasDirModeBeenSet()
        ? info.dirMode : getUnixMode(resource, context.zipFile, info.dirMode);
    
    addDirectoryResource(resource, name, info.prefix, context.base, 
                         context.zOut, info.dirMode, thisDirMode);
}

private void handleFileResource(Resource resource, String name, 
                               ArchiveFileSetInfo info, 
                               ResourceProcessingContext context) 
    throws IOException {
    addParentDirs(context.base, name, context.zOut, info.prefix, info.dirMode);

    if (context.dealingWithFiles) {
        File f = FILE_UTILS.resolveFile(context.base, resource.getName());
        zipFile(f, context.zOut, info.prefix + name, info.fileMode);
    } else {
        int thisFileMode = info.zfs != null && info.zfs.hasFileModeBeenSet()
            ? info.fileMode : getUnixMode(resource, context.zipFile, info.fileMode);
        
        File srcFile = info.zfs == null ? null : info.zfs.getSrc(getProject());
        addResource(resource, name, info.prefix, context.zOut, 
                   thisFileMode, context.zipFile, srcFile);
    }
}

private void closeZipFile(ZipFile zf) throws IOException {
    if (zf != null) {
        zf.close();
    }
}

private static class ArchiveFileSetInfo {
    String prefix = "";
    String fullpath = "";
    int dirMode = ArchiveFileSet.DEFAULT_DIR_MODE;
    int fileMode = ArchiveFileSet.DEFAULT_FILE_MODE;
    ArchiveFileSet zfs = null;
}

private static class ResourceProcessingContext {
    ZipOutputStream zOut;
    boolean dealingWithFiles;
    File base;
    ZipFile zipFile;
}