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
        ResourceProcessor processor = createResourceProcessor(fileset, config, zOut);
        processor.setZipFile(zf);
        
        for (int i = 0; i < resources.length; i++) {
            processSingleResource(resources[i], zOut, config, processor);
        }
    } finally {
        if (zf != null) {
            zf.close();
        }
    }
}

private ResourceProcessor createResourceProcessor(FileSet fileset, 
                                                   ArchiveFileSetConfig config, 
                                                   ZipOutputStream zOut) {
    boolean dealingWithFiles = (config.zfs == null || config.zfs.getSrc(getProject()) == null);
    File base = dealingWithFiles ? fileset.getDir(getProject()) : null;
    
    if (dealingWithFiles) {
        return new FileResourceProcessor(base, config, zOut);
    } else {
        return new ArchiveResourceProcessor(base, config, zOut);
    }
}

private void processSingleResource(Resource resource, ZipOutputStream zOut, 
                                   ArchiveFileSetConfig config, 
                                   ResourceProcessor processor) 
    throws IOException {
    String name = getResourceName(resource, config);
    
    if ("".equals(name)) {
        return;
    }

    if (resource.isDirectory()) {
        processDirectoryResource(resource, name, zOut, config, processor);
    } else {
        processFileResource(resource, name, zOut, config, processor);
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
                                      ZipOutputStream zOut, 
                                      ArchiveFileSetConfig config, 
                                      ResourceProcessor processor) 
    throws IOException {
    if (doFilesonly) {
        return;
    }
    
    int thisDirMode = config.zfs != null && config.zfs.hasDirModeBeenSet()
        ? config.dirMode : getUnixMode(resource, processor.getZipFile(), config.dirMode);
    
    addDirectoryResource(resource, name, config.prefix, processor.getBase(), 
                         zOut, config.dirMode, thisDirMode);
}

private void processFileResource(Resource resource, String name, 
                                 ZipOutputStream zOut, 
                                 ArchiveFileSetConfig config, 
                                 ResourceProcessor processor) 
    throws IOException {
    addParentDirs(processor.getBase(), name, zOut, config.prefix, config.dirMode);
    processor.processResource(resource, name);
}

private interface ResourceProcessor {
    void processResource(Resource resource, String name) throws IOException;
    ZipFile getZipFile();
    File getBase();
    void setZipFile(ZipFile zf);
}

private class FileResourceProcessor implements ResourceProcessor {
    private File base;
    private ArchiveFileSetConfig config;
    private ZipOutputStream zOut;
    private ZipFile zf;

    public FileResourceProcessor(File base, ArchiveFileSetConfig config, 
                                ZipOutputStream zOut) {
        this.base = base;
        this.config = config;
        this.zOut = zOut;
    }

    public void processResource(Resource resource, String name) throws IOException {
        File f = FILE_UTILS.resolveFile(base, resource.getName());
        zipFile(f, zOut, config.prefix + name, config.fileMode);
    }

    public ZipFile getZipFile() { return zf; }
    public File getBase() { return base; }
    public void setZipFile(ZipFile zf) { this.zf = zf; }
}

private class ArchiveResourceProcessor implements ResourceProcessor {
    private File base;
    private ArchiveFileSetConfig config;
    private ZipOutputStream zOut;
    private ZipFile zf;

    public ArchiveResourceProcessor(File base, ArchiveFileSetConfig config, 
                                   ZipOutputStream zOut) {
        this.base = base;
        this.config = config;
        this.zOut = zOut;
    }

    public void processResource(Resource resource, String name) throws IOException {
        int thisFileMode = config.zfs != null && config.zfs.hasFileModeBeenSet()
            ? config.fileMode : getUnixMode(resource, zf, config.fileMode);
        
        addResource(resource, name, config.prefix, zOut, thisFileMode, zf,
                   config.zfs == null ? null : config.zfs.getSrc(getProject()));
    }

    public ZipFile getZipFile() { return zf; }
    public File getBase() { return base; }
    public void setZipFile(ZipFile zf) { this.zf = zf; }
}

private static class ArchiveFileSetConfig {
    ArchiveFileSet zfs = null;
    String prefix = "";
    String fullpath = "";
    int dirMode = ArchiveFileSet.DEFAULT_DIR_MODE;
    int fileMode = ArchiveFileSet.DEFAULT_FILE_MODE;
    Resource[] resources;
}