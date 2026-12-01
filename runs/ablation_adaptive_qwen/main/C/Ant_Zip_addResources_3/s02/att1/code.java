protected final void addResources(FileSet fileset, Resource[] resources,
                                  ZipOutputStream zOut)
    throws IOException
{
    ArchiveFileSetConfig config = extractArchiveFileSetConfig(fileset);
    
    validatePrefixAndFullpath(config);
    
    if (config.prefix.length() > 0) {
        handlePrefixPath(config, zOut);
    }

    ZipFile zf = null;
    try {
        ResourceProcessingContext context = initializeResourceContext(fileset, config);
        zf = context.zf;
        
        processResources(resources, config, context, zOut);

    } finally {
        closeZipFile(zf);
    }
}

private ArchiveFileSetConfig extractArchiveFileSetConfig(FileSet fileset) {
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

private void validatePrefixAndFullpath(ArchiveFileSetConfig config) {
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

private void handlePrefixPath(ArchiveFileSetConfig config, ZipOutputStream zOut) 
    throws IOException {
    if (!config.prefix.endsWith("/") && !config.prefix.endsWith("\\")) {
        config.prefix += "/";
    }
    addParentDirs(null, config.prefix, zOut, "", config.dirMode);
}

private ResourceProcessingContext initializeResourceContext(FileSet fileset, 
                                                           ArchiveFileSetConfig config) {
    ResourceProcessingContext context = new ResourceProcessingContext();
    
    if (config.zfs == null || config.zfs.getSrc(getProject()) == null) {
        context.dealingWithFiles = true;
        context.base = fileset.getDir(getProject());
    } else if (config.zfs instanceof ZipFileSet) {
        try {
            context.zf = new ZipFile(config.zfs.getSrc(getProject()), encoding);
        } catch (IOException e) {
            // Exception will be handled by caller
            throw new RuntimeException(e);
        }
    }
    
    return context;
}

private void processResources(Resource[] resources, 
                              ArchiveFileSetConfig config,
                              ResourceProcessingContext context,
                              ZipOutputStream zOut) throws IOException {
    for (int i = 0; i < resources.length; i++) {
        String name = getResourceName(resources[i], config.fullpath);
        
        if ("".equals(name)) {
            continue;
        }

        if (resources[i].isDirectory()) {
            processDirectoryResource(resources[i], name, config, context, zOut);
        } else {
            processFileResource(resources[i], name, config, context, zOut);
        }
    }
}

private String getResourceName(Resource resource, String fullpath) {
    String name;
    if (fullpath.length() > 0) {
        name = fullpath;
    } else {
        name = resource.getName();
    }
    return name.replace(File.separatorChar, '/');
}

private void processDirectoryResource(Resource resource, 
                                     String name,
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

private void processFileResource(Resource resource,
                                String name,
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

// Helper classes to encapsulate configuration and context data
private static class ArchiveFileSetConfig {
    ArchiveFileSet zfs = null;
    String prefix = "";
    String fullpath = "";
    int dirMode = ArchiveFileSet.DEFAULT_DIR_MODE;
    int fileMode = ArchiveFileSet.DEFAULT_FILE_MODE;
}

private static class ResourceProcessingContext {
    boolean dealingWithFiles = false;
    File base = null;
    ZipFile zf = null;
}