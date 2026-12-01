protected final void addResources(FileSet fileset, Resource[] resources,
                                  ZipOutputStream zOut)
    throws IOException
{
    ArchiveFileSetConfig config = extractConfiguration(fileset);
    
    validateConfiguration(config, resources);
    
    preparePrefixPath(config);

    ZipFile zf = null;
    try {
        ResourceProcessingContext context = createProcessingContext(config, fileset);
        if (context.usesZipFile()) {
            zf = new ZipFile(context.getSourceFile(), encoding);
        }

        processResources(resources, config, context, zOut, zf);
        
    } finally {
        closeZipFile(zf);
    }
}

private ArchiveFileSetConfig extractConfiguration(FileSet fileset) {
    ArchiveFileSetConfig config = new ArchiveFileSetConfig();
    
    if (fileset instanceof ArchiveFileSet) {
        ArchiveFileSet zfs = (ArchiveFileSet) fileset;
        config.prefix = zfs.getPrefix(getProject());
        config.fullpath = zfs.getFullpath(getProject());
        config.dirMode = zfs.getDirMode(getProject());
        config.fileMode = zfs.getFileMode(getProject());
        config.archiveFileSet = zfs;
    }
    
    return config;
}

private void validateConfiguration(ArchiveFileSetConfig config, Resource[] resources) {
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
    }
}

private ResourceProcessingContext createProcessingContext(ArchiveFileSetConfig config, 
                                                          FileSet fileset) {
    ResourceProcessingContext context = new ResourceProcessingContext();
    
    if (config.archiveFileSet == null || config.archiveFileSet.getSrc(getProject()) == null) {
        context.dealingWithFiles = true;
        context.base = fileset.getDir(getProject());
    } else if (config.archiveFileSet instanceof ZipFileSet) {
        context.dealingWithFiles = false;
    }
    
    return context;
}

private void processResources(Resource[] resources, 
                             ArchiveFileSetConfig config,
                             ResourceProcessingContext context,
                             ZipOutputStream zOut, 
                             ZipFile zf) throws IOException {
    
    for (int i = 0; i < resources.length; i++) {
        String resourceName = getResourceName(resources[i], config.fullpath);
        
        if ("".equals(resourceName)) {
            continue;
        }

        resourceName = resourceName.replace(File.separatorChar, '/');

        if (resources[i].isDirectory()) {
            processDirectoryResource(resources[i], resourceName, config, context, zOut, zf);
        } else {
            processFileResource(resources[i], resourceName, config, context, zOut, zf);
        }
    }
}

private String getResourceName(Resource resource, String fullpath) {
    if (fullpath.length() > 0) {
        return fullpath;
    } else {
        return resource.getName();
    }
}

private void processDirectoryResource(Resource resource, 
                                     String name, 
                                     ArchiveFileSetConfig config,
                                     ResourceProcessingContext context,
                                     ZipOutputStream zOut, 
                                     ZipFile zf) throws IOException {
    if (doFilesonly) {
        return;
    }
    
    int effectiveDirMode = calculateEffectiveMode(
        config.archiveFileSet, 
        resource, 
        zf, 
        config.dirMode, 
        true);
    
    addDirectoryResource(resource, name, config.prefix,
                         context.base, zOut,
                         config.dirMode, effectiveDirMode);
}

private void processFileResource(Resource resource, 
                                String name, 
                                ArchiveFileSetConfig config,
                                ResourceProcessingContext context,
                                ZipOutputStream zOut, 
                                ZipFile zf) throws IOException {
    
    addParentDirs(context.base, name, zOut, config.prefix, config.dirMode);

    if (context.dealingWithFiles) {
        File f = FILE_UTILS.resolveFile(context.base, resource.getName());
        zipFile(f, zOut, config.prefix + name, config.fileMode);
    } else {
        int effectiveFileMode = calculateEffectiveMode(
            config.archiveFileSet, 
            resource, 
            zf, 
            config.fileMode, 
            false);
            
        addResource(resource, name, config.prefix,
                    zOut, effectiveFileMode, zf,
                    config.archiveFileSet == null
                    ? null : config.archiveFileSet.getSrc(getProject()));
    }
}

private int calculateEffectiveMode(ArchiveFileSet archiveFileSet, 
                                  Resource resource, 
                                  ZipFile zf, 
                                  int defaultMode, 
                                  boolean isDirectory) {
    if (archiveFileSet != null) {
        if (isDirectory && archiveFileSet.hasDirModeBeenSet()) {
            return defaultMode;
        } else if (!isDirectory && archiveFileSet.hasFileModeBeenSet()) {
            return defaultMode;
        }
    }
    return getUnixMode(resource, zf, defaultMode);
}

private void closeZipFile(ZipFile zf) throws IOException {
    if (zf != null) {
        zf.close();
    }
}

private static class ArchiveFileSetConfig {
    String prefix = "";
    String fullpath = "";
    int dirMode = ArchiveFileSet.DEFAULT_DIR_MODE;
    int fileMode = ArchiveFileSet.DEFAULT_FILE_MODE;
    ArchiveFileSet archiveFileSet = null;
}

private static class ResourceProcessingContext {
    boolean dealingWithFiles = false;
    File base = null;
    
    boolean usesZipFile() {
        return !dealingWithFiles && base == null;
    }
    
    File getSourceFile() {
        return base;
    }
}