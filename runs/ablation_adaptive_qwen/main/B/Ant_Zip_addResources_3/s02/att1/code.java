protected final void addResources(FileSet fileset, Resource[] resources,
                                  ZipOutputStream zOut)
    throws IOException
{
    ArchiveFileSetConfig config = extractFileSetConfig(fileset);
    validateFileSetConfig(config);
    
    preparePrefix(config, zOut);
    
    processResources(fileset, resources, zOut, config);
}

private ArchiveFileSetConfig extractFileSetConfig(FileSet fileset) {
    ArchiveFileSetConfig config = new ArchiveFileSetConfig();
    
    if (fileset instanceof ArchiveFileSet) {
        ArchiveFileSet zfs = (ArchiveFileSet) fileset;
        config.zfs = zfs;
        config.prefix = zfs.getPrefix(getProject());
        config.fullpath = zfs.getFullpath(getProject());
        config.dirMode = zfs.getDirMode(getProject());
        config.fileMode = zfs.getFileMode(getProject());
    }
    
    return config;
}

private void validateFileSetConfig(ArchiveFileSetConfig config) {
    if (config.prefix.length() > 0 && config.fullpath.length() > 0) {
        throw new BuildException("Both prefix and fullpath attributes must"
                                 + " not be set on the same fileset.");
    }

    if (config.resources.length != 1 && config.fullpath.length() > 0) {
        throw new BuildException("fullpath attribute may only be specified"
                                 + " for filesets that specify a single"
                                 + " file.");
    }
}

private void preparePrefix(ArchiveFileSetConfig config, ZipOutputStream zOut) 
    throws IOException {
    if (config.prefix.length() > 0) {
        if (!config.prefix.endsWith("/") && !config.prefix.endsWith("\\")) {
            config.prefix += "/";
        }
        addParentDirs(null, config.prefix, zOut, "", config.dirMode);
    }
}

private void processResources(FileSet fileset, Resource[] resources, 
                              ZipOutputStream zOut, ArchiveFileSetConfig config) 
    throws IOException {
    ZipFile zf = null;
    try {
        ResourceProcessingContext context = createProcessingContext(config, fileset);
        
        if (context.zf != null) {
            zf = context.zf;
        }
        
        for (int i = 0; i < resources.length; i++) {
            processSingleResource(resources[i], zOut, config, context);
        }
    } finally {
        if (zf != null) {
            zf.close();
        }
    }
}

private ResourceProcessingContext createProcessingContext(ArchiveFileSetConfig config, 
                                                          FileSet fileset) {
    ResourceProcessingContext context = new ResourceProcessingContext();
    
    if (config.zfs == null || config.zfs.getSrc(getProject()) == null) {
        context.dealingWithFiles = true;
        context.base = fileset.getDir(getProject());
    } else if (config.zfs instanceof ZipFileSet) {
        try {
            context.zf = new ZipFile(config.zfs.getSrc(getProject()), encoding);
        } catch (IOException e) {
            // Handle appropriately
        }
    }
    
    return context;
}

private void processSingleResource(Resource resource, ZipOutputStream zOut, 
                                   ArchiveFileSetConfig config, 
                                   ResourceProcessingContext context) 
    throws IOException {
    String name = getResourceName(resource, config);
    
    if ("".equals(name)) {
        return;
    }
    
    if (resource.isDirectory()) {
        processDirectoryResource(resource, name, zOut, config, context);
    } else {
        processFileResource(resource, name, zOut, config, context);
    }
}

private String getResourceName(Resource resource, ArchiveFileSetConfig config) {
    String name;
    if (config.fullpath.length() > 0) {
        name = config.fullpath;
    } else {
        name = resource.getName();
    }
    return name.replace(File.separatorChar, '/');
}

private void processDirectoryResource(Resource resource, String name, 
                                      ZipOutputStream zOut, ArchiveFileSetConfig config,
                                      ResourceProcessingContext context) 
    throws IOException {
    if (doFilesonly) {
        return;
    }
    
    int thisDirMode = config.zfs != null && config.zfs.hasDirModeBeenSet()
        ? config.dirMode : getUnixMode(resource, context.zf, config.dirMode);
    
    addDirectoryResource(resource, name, config.prefix, context.base, zOut,
                         config.dirMode, thisDirMode);
}

private void processFileResource(Resource resource, String name, 
                                 ZipOutputStream zOut, ArchiveFileSetConfig config,
                                 ResourceProcessingContext context) 
    throws IOException {
    addParentDirs(context.base, name, zOut, config.prefix, config.dirMode);
    
    if (context.dealingWithFiles) {
        File f = FILE_UTILS.resolveFile(context.base, resource.getName());
        zipFile(f, zOut, config.prefix + name, config.fileMode);
    } else {
        int thisFileMode = config.zfs != null && config.zfs.hasFileModeBeenSet()
            ? config.fileMode : getUnixMode(resource, context.zf, config.fileMode);
        
        addResource(resource, name, config.prefix, zOut, thisFileMode, 
                    context.zf, config.zfs == null ? null : config.zfs.getSrc(getProject()));
    }
}

// Helper classes to encapsulate configuration and context data
private static class ArchiveFileSetConfig {
    ArchiveFileSet zfs;
    String prefix = "";
    String fullpath = "";
    int dirMode = ArchiveFileSet.DEFAULT_DIR_MODE;
    int fileMode = ArchiveFileSet.DEFAULT_DIR_MODE;
    Resource[] resources;
}

private static class ResourceProcessingContext {
    boolean dealingWithFiles = false;
    File base = null;
    ZipFile zf = null;
}