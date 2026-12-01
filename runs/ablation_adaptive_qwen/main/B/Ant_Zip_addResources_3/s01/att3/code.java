protected final void addResources(FileSet fileset, Resource[] resources,
                                  ZipOutputStream zOut)
    throws IOException {

    ResourceProcessor processor = new ResourceProcessor(fileset, resources, zOut);
    processor.process();
}

private class ResourceProcessor {
    private final FileSet fileset;
    private final Resource[] resources;
    private final ZipOutputStream zOut;
    private String prefix = "";
    private String fullpath = "";
    private int dirMode = ArchiveFileSet.DEFAULT_DIR_MODE;
    private int fileMode = ArchiveFileSet.DEFAULT_FILE_MODE;
    private ArchiveFileSet zfs = null;
    private ZipFile zf = null;

    public ResourceProcessor(FileSet fileset, Resource[] resources, ZipOutputStream zOut) {
        this.fileset = fileset;
        this.resources = resources;
        this.zOut = zOut;
    }

    public void process() throws IOException {
        initializeAttributes();
        validateAttributes();
        processResources();
    }

    private void initializeAttributes() {
        if (fileset instanceof ArchiveFileSet) {
            zfs = (ArchiveFileSet) fileset;
            prefix = zfs.getPrefix(getProject());
            fullpath = zfs.getFullpath(getProject());
            dirMode = zfs.getDirMode(getProject());
            fileMode = zfs.getFileMode(getProject());
        }
    }

    private void validateAttributes() {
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

    private void processResources() throws IOException {
        try {
            prepareProcessing();
            for (int i = 0; i < resources.length; i++) {
                processResource(resources[i]);
            }
        } finally {
            cleanup();
        }
    }

    private void prepareProcessing() throws IOException {
        if (prefix.length() > 0) {
            if (!prefix.endsWith("/") && !prefix.endsWith("\\")) {
                prefix += "/";
            }
            addParentDirs(null, prefix, zOut, "", dirMode);
        }
        
        if (zfs != null && zfs.getSrc(getProject()) != null && zfs instanceof ZipFileSet) {
            zf = new ZipFile(zfs.getSrc(getProject()), encoding);
        }
    }

    private void processResource(Resource resource) throws IOException {
        String name = getResourceName(resource);
        if ("".equals(name)) {
            return;
        }

        if (resource.isDirectory()) {
            processDirectoryResource(resource, name);
        } else {
            processFileResource(resource, name);
        }
    }

    private String getResourceName(Resource resource) {
        String name;
        if (fullpath.length() > 0) {
            name = fullpath;
        } else {
            name = resource.getName();
        }
        return name.replace(File.separatorChar, '/');
    }

    private void processDirectoryResource(Resource resource, String name) throws IOException {
        if (doFilesonly) {
            return;
        }
        int thisDirMode = zfs != null && zfs.hasDirModeBeenSet()
            ? dirMode : getUnixMode(resource, zf, dirMode);
        addDirectoryResource(resource, name, prefix, getFileBase(), zOut, dirMode, thisDirMode);
    }

    private void processFileResource(Resource resource, String name) throws IOException {
        addParentDirs(getFileBase(), name, zOut, prefix, dirMode);
        
        if (isDealingWithFiles()) {
            File f = FILE_UTILS.resolveFile(getFileBase(), resource.getName());
            zipFile(f, zOut, prefix + name, fileMode);
        } else {
            int thisFileMode = zfs != null && zfs.hasFileModeBeenSet()
                ? fileMode : getUnixMode(resource, zf, fileMode);
            addResource(resource, name, prefix, zOut, thisFileMode, zf,
                       zfs == null ? null : zfs.getSrc(getProject()));
        }
    }

    private File getFileBase() {
        return (zfs == null || zfs.getSrc(getProject()) == null) 
            ? fileset.getDir(getProject()) : null;
    }

    private boolean isDealingWithFiles() {
        return zfs == null || zfs.getSrc(getProject()) == null;
    }

    private void cleanup() {
        if (zf != null) {
            try {
                zf.close();
            } catch (IOException e) {
                // Ignore cleanup exceptions
            }
        }
    }
}