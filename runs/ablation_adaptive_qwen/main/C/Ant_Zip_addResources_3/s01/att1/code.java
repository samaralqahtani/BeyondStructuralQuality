protected final void addResources(FileSet fileset, Resource[] resources,
                                  ZipOutputStream zOut)
    throws IOException
{
    ArchiveFileSetConfig config = extractArchiveFileSetConfig(fileset);
    validateConfig(config, resources);
    
    preparePrefix(config, zOut);
    
    ZipFile zf = null;
    try {
        ResourceProcessingContext context = createProcessingContext(fileset, config, zOut);
        zf = context.zf;
        
        for (int i = 0; i < resources.length; i++) {
            processResource(resources[i], config, context, zOut);
        }
    } finally {
        closeZipFile(zf);
    }
}

private ArchiveFileSetConfig extractArchiveFileSetConfig(FileSet fileset) {
    ArchiveFileSetConfig config = new ArchiveFileSetConfig();
    
    if (fileset instanceof ArchiveFileSet) {
        ArchiveFileSet zfs = (ArchiveFileSet) fileset;
        config.prefix = zfs.getPrefix(getProject());
        config.fullpath = zfs.getFullpath(getProject());
        config.dirMode = zfs.getDirMode(getProject());
        config.fileMode = zfs.getFileMode(getProject());
        config.zfs = zfs;
    }
    
    return config;
}

private void validateConfig(ArchiveFileSetConfig config, Resource[] resources) {
    if (config.prefix.length() > 0 && config.fullpath.length() > 0) {
        throw new BuildException("Both prefix and fullpath attributes must"
                                 + " not be set on the same fileset.");
    }

    if (resources.length != 1 && config.fullpath.length() > 0) {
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

private ResourceProcessingContext createProcessingContext(FileSet fileset, 
                                                           ArchiveFileSetConfig config,
                                                           ZipOutputStream zOut) {
    ResourceProcessingContext context = new ResourceProcessingContext();
    
    if (config.zfs == null || config.zfs.getSrc(getProject()) == null) {
        context.dealingWithFiles = true;
        context.base = fileset.getDir(getProject());
    } else if (config.zfs instanceof ZipFileSet) {
        context.zf = new ZipFile(config.zfs.getSrc(getProject()), encoding);
    }
    
    context.zOut = zOut;
    return context;
}

private void processResource(Resource resource, ArchiveFileSetConfig config,
                             ResourceProcessingContext context, 
                             ZipOutputStream zOut) throws IOException {
    String name = getResourceName(resource, config);
    
    if ("".equals(name)) {
        return;
    }

    if (resource.isDirectory()) {
        processDirectoryResource(resource, name, config, context, zOut);
    } else {
        processFileResource(resource, name, config, context, zOut);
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
                                      ArchiveFileSetConfig config,
                                      ResourceProcessingContext context,
                                      ZipOutputStream zOut) throws IOException {
    if (doFilesonly) {
        return;
    }
    
    int thisDirMode = config.zfs != null && config.zfs.hasDirModeBeenSet()
        ? config.dirMode : getUnixMode(resource, context.zf, config.dirMode);
    
    addDirectoryResource(resource, name, config.prefix,
                         context.base, zOut,
                         config.dirMode, thisDirMode);
}

private void processFileResource(Resource resource, String name,
                                 ArchiveFileSetConfig config,
                                 ResourceProcessingContext context,
                                 ZipOutputStream zOut) throws IOException {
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

private void closeZipFile(ZipFile zf) {
    if (zf != null) {
        try {
            zf.close();
        } catch (IOException e) {
            // Ignore cleanup exceptions
        }
    }
}

// Helper classes to encapsulate configuration and context
private static class ArchiveFileSetConfig {
    String prefix = "";
    String fullpath = "";
    int dirMode = ArchiveFileSet.DEFAULT_DIR_MODE;
    int fileMode = ArchiveFileSet.DEFAULT_FILE_MODE;
    ArchiveFileSet zfs = null;
}

private static class ResourceProcessingContext {
    boolean dealingWithFiles = false;
    File base = null;
    ZipFile zf = null;
    ZipOutputStream zOut = null;
}