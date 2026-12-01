protected final void addResources(FileSet fileset, Resource[] resources,
                                  ZipOutputStream zOut)
    throws IOException
{
    ArchiveFileSetConfig config = extractArchiveFileSetConfig(fileset);
    validateArchiveFileSetConfig(config);
    
    preparePrefixPath(config);

    ZipFile zf = null;
    try {
        ResourceProcessingContext context = initializeResourceProcessing(fileset, config);
        zf = context.zipFile;

        for (int i = 0; i < resources.length; i++) {
            String resourceName = normalizeResourceName(resources[i], config.fullpath);
            
            if (shouldSkipResource(resourceName)) {
                continue;
            }

            if (resources[i].isDirectory()) {
                processDirectoryResource(context, resources[i], resourceName, 
                                        config, zOut);
            } else {
                processFileResource(context, resources[i], resourceName, 
                                   config, zOut);
            }
        }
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

private void validateArchiveFileSetConfig(ArchiveFileSetConfig config) {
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

private void preparePrefixPath(ArchiveFileSetConfig config) {
    if (config.prefix.length() > 0) {
        if (!config.prefix.endsWith("/") && !config.prefix.endsWith("\\")) {
            config.prefix += "/";
        }
        try {
            addParentDirs(null, config.prefix, zOut, "", config.dirMode);
        } catch (IOException e) {
            // Handle appropriately based on your error handling strategy
        }
    }
}

private ResourceProcessingContext initializeResourceProcessing(FileSet fileset, 
                                                              ArchiveFileSetConfig config) {
    ResourceProcessingContext context = new ResourceProcessingContext();
    context.dealingWithFiles = (config.zfs == null || config.zfs.getSrc(getProject()) == null);
    
    if (context.dealingWithFiles) {
        context.base = fileset.getDir(getProject());
    } else if (config.zfs instanceof ZipFileSet) {
        try {
            context.zipFile = new ZipFile(config.zfs.getSrc(getProject()), encoding);
        } catch (IOException e) {
            // Handle appropriately
        }
    }
    
    return context;
}

private String normalizeResourceName(Resource resource, String fullpath) {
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

private void processDirectoryResource(ResourceProcessingContext context,
                                    Resource resource,
                                    String resourceName,
                                    ArchiveFileSetConfig config,
                                    ZipOutputStream zOut) throws IOException {
    if (doFilesonly) {
        return;
    }
    
    int thisDirMode = determineDirectoryMode(config, resource, context.zipFile);
    addDirectoryResource(resource, resourceName, config.prefix,
                         context.base, zOut,
                         config.dirMode, thisDirMode);
}

private void processFileResource(ResourceProcessingContext context,
                               Resource resource,
                               String resourceName,
                               ArchiveFileSetConfig config,
                               ZipOutputStream zOut) throws IOException {
    addParentDirs(context.base, resourceName, zOut, config.prefix, config.dirMode);

    if (context.dealingWithFiles) {
        File f = FILE_UTILS.resolveFile(context.base, resource.getName());
        zipFile(f, zOut, config.prefix + resourceName, config.fileMode);
    } else {
        int thisFileMode = determine FileMode(config, resource, context.zipFile);
        addResource(resource, resourceName, config.prefix,
                    zOut, thisFileMode, context.zipFile,
                    config.zfs == null ? null : config.zfs.getSrc(getProject()));
    }
}

private int determineDirectoryMode(ArchiveFileSetConfig config, Resource resource, ZipFile zf) {
    return config.zfs != null && config.zfs.hasDirModeBeenSet()
           ? config.dirMode : getUnixMode(resource, zf, config.dirMode);
}

private int determineFileMode(ArchiveFileSetConfig config, Resource resource, ZipFile zf) {
    return config.zfs != null && config.zfs.hasFileModeBeenSet()
           ? config.fileMode : getUnixMode(resource, zf, config.fileMode);
}

private void closeZipFile(ZipFile zf) {
    if (zf != null) {
        try {
            zf.close();
        } catch (IOException e) {
            // Log or handle appropriately
        }
    }
}

// Helper classes to encapsulate configuration and context
private static class ArchiveFileSetConfig {
    ArchiveFileSet zfs;
    String prefix = "";
    String fullpath = "";
    int dirMode = ArchiveFileSet.DEFAULT_DIR_MODE;
    int fileMode = ArchiveFileSet.DEFAULT_FILE_MODE;
}

private static class ResourceProcessingContext {
    boolean dealingWithFiles;
    File base;
    ZipFile zipFile;
}