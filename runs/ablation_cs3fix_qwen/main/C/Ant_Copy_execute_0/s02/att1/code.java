public void execute() throws BuildException {
    File savedFile = file; // may be altered in validateAttributes
    File savedDestFile = destFile;
    File savedDestDir = destDir;
    ResourceCollection savedRc = getResourceToSave();
    
    try {
        validateAndCopy();
    } finally {
        cleanup(savedFile, savedDestFile, savedDestDir, savedRc);
    }
}

private ResourceCollection getResourceToSave() {
    if (file == null && destFile != null && rcs.size() == 1) {
        return (ResourceCollection) rcs.elementAt(0);
    }
    return null;
}

private void validateAndCopy() throws BuildException {
    validateConfiguration();
    copySingleFile();
    processResourceCollections();
    doFileOperations();
    processNonFileResources();
}

private void validateConfiguration() throws BuildException {
    try {
        validateAttributes();
    } catch (BuildException e) {
        if (shouldFailOnError(e)) {
            throw e;
        } else {
            log("Warning: " + getMessage(e), Project.MSG_ERR);
            return;
        }
    }
}

private boolean shouldFailOnError(BuildException e) {
    return failonerror || !getMessage(e).equals(MSG_WHEN_COPYING_EMPTY_RC_TO_FILE);
}

private void processResourceCollections() throws BuildException {
    ResourceCollectionProcessor processor = new ResourceCollectionProcessor(this);
    processor.processResourceCollections(rcs, getProject());
    iterateOverBaseDirs(processor.getBaseDirs(), processor.getDirsByBasedir(), processor.getFilesByBasedir());
}

private void processNonFileResources() {
    NonFileResourceHandler handler = new NonFileResourceHandler(this);
    handler.handleNonFileResources(rcs, destDir, singleResource, destFile);
}

private void cleanup(File savedFile, File savedDestFile, File savedDestDir, ResourceCollection savedRc) {
    // clean up again, so this instance can be used a second time
    singleResource = null;
    file = savedFile;
    destFile = savedDestFile;
    destDir = savedDestDir;
    if (savedRc != null) {
        rcs.insertElementAt(savedRc, 0);
    }
    fileCopyMap.clear();
    dirCopyMap.clear();
    completeDirMap.clear();
}

// Helper class to encapsulate resource collection processing logic
private static class ResourceCollectionProcessor {
    private Copy copyInstance;
    private HashMap filesByBasedir = new HashMap();
    private HashMap dirsByBasedir = new HashMap();
    private HashSet baseDirs = new HashSet();

    public ResourceCollectionProcessor(Copy copyInstance) {
        this.copyInstance = copyInstance;
    }

    public void processResourceCollections(Vector rcs, Project project) throws BuildException {
        final int size = rcs.size();
        for (int i = 0; i < size; i++) {
            ResourceCollection rc = (ResourceCollection) rcs.elementAt(i);
            processResourceCollection(rc, project);
        }
    }

    private void processResourceCollection(ResourceCollection rc, Project project) throws BuildException {
        if (isFileSetWithFileSystemOnly(rc)) {
            processFileSet((FileSet) rc, project);
        } else {
            processNonFileSetResources(rc, project);
        }
    }

    private boolean isFileSetWithFileSystemOnly(ResourceCollection rc) {
        return rc instanceof FileSet && rc.isFilesystemOnly();
    }

    private void processFileSet(FileSet fs, Project project) throws BuildException {
        DirectoryScanner ds = getDirectoryScanner(fs, project);
        if (ds == null) return;

        File fromDir = fs.getDir(project);
        String[] srcFiles = ds.getIncludedFiles();
        String[] srcDirs = ds.getIncludedDirectories();

        handleCompleteDirectoryMapping(fs, ds, fromDir);
        addResourcesToMaps(fromDir, srcFiles, srcDirs);
        baseDirs.add(fromDir);
    }

    private DirectoryScanner getDirectoryScanner(FileSet fs, Project project) {
        try {
            return fs.getDirectoryScanner(project);
        } catch (BuildException e) {
            return handleDirectoryScannerException(e);
        }
    }

    private DirectoryScanner handleDirectoryScannerException(BuildException e) {
        if (copyInstance.failonerror || !copyInstance.getMessage(e).endsWith(
                DirectoryScanner.DOES_NOT_EXIST_POSTFIX)) {
            throw e;
        } else {
            if (!copyInstance.quiet) {
                copyInstance.log("Warning: " + copyInstance.getMessage(e), Project.MSG_ERR);
            }
            return null;
        }
    }

    private void handleCompleteDirectoryMapping(FileSet fs, DirectoryScanner ds, File fromDir) {
        if (!copyInstance.flatten && copyInstance.mapperElement == null
                && ds.isEverythingIncluded() && !fs.hasPatterns()) {
            copyInstance.completeDirMap.put(fromDir, copyInstance.destDir);
        }
    }

    private void addResourcesToMaps(File fromDir, String[] srcFiles, String[] srcDirs) {
        Copy.add(fromDir, srcFiles, filesByBasedir);
        Copy.add(fromDir, srcDirs, dirsByBasedir);
    }

    private void processNonFileSetResources(ResourceCollection rc, Project project) throws BuildException {
        if (!rc.isFilesystemOnly() && !copyInstance.supportsNonFileResources()) {
            throw new BuildException("Only FileSystem resources are supported.");
        }

        Iterator resources = rc.iterator();
        while (resources.hasNext()) {
            processResource((Resource) resources.next(), project);
        }
    }

    private void processResource(Resource r, Project project) throws BuildException {
        if (!r.isExists()) {
            handleMissingResource(r);
            return;
        }

        ResourceInfo info = extractResourceInfo(r, project);
        if (r.isDirectory() || info.fp != null) {
            add(info.baseDir, info.name, r.isDirectory() ? dirsByBasedir : filesByBasedir);
            baseDirs.add(info.baseDir);
        } else {
            // Handle non-file resources - this would need to be handled elsewhere
        }
    }

    private void handleMissingResource(Resource r) {
        String message = "Warning: Could not find resource " + r.toLongString() + " to copy.";
        if (!copyInstance.failonerror) {
            if (!copyInstance.quiet) {
                copyInstance.log(message, Project.MSG_ERR);
            }
        } else {
            throw new BuildException(message);
        }
    }

    private ResourceInfo extractResourceInfo(Resource r, Project project) {
        ResourceInfo info = new ResourceInfo();
        info.baseDir = Copy.NULL_FILE_PLACEHOLDER;
        info.name = r.getName();
        
        info.fp = (FileProvider) r.as(FileProvider.class);
        if (info.fp != null) {
            FileResource fr = ResourceUtils.asFileResource(info.fp);
            info.baseDir = Copy.getKeyFile(fr.getBaseDir());
            if (fr.getBaseDir() == null) {
                info.name = fr.getFile().getAbsolutePath();
            }
        }
        return info;
    }

    private static class ResourceInfo {
        File baseDir;
        String name;
        FileProvider fp;
    }

    public HashSet getBaseDirs() { return baseDirs; }
    public HashMap getFilesByBasedir() { return filesByBasedir; }
    public HashMap getDirsByBasedir() { return dirsByBasedir; }
}

// Helper class to handle non-file resources
private static class NonFileResourceHandler {
    private Copy copyInstance;

    public NonFileResourceHandler(Copy copyInstance) {
        this.copyInstance = copyInstance;
    }

    public void handleNonFileResources(Vector rcs, File destDir, Resource singleResource, File destFile) {
        ArrayList nonFileResources = collectNonFileResources(rcs);
        
        if (nonFileResources.size() > 0 || singleResource != null) {
            processNonFileResourceOperations(nonFileResources, singleResource, destDir, destFile);
        }
    }

    private ArrayList collectNonFileResources(Vector rcs) {
        ArrayList nonFileResources = new ArrayList();
        // Logic to collect non-file resources would go here
        return nonFileResources;
    }

    private void processNonFileResourceOperations(ArrayList nonFileResources, Resource singleResource, 
            File destDir, File destFile) {
        Resource[] nonFiles = (Resource[]) nonFileResources.toArray(new Resource[nonFileResources.size()]);
        // restrict to out-of-date resources
        Map map = copyInstance.scan(nonFiles, destDir);
        if (singleResource != null) {
            map.put(singleResource, new String[]{destFile.getAbsolutePath()});
        }
        
        try {
            copyInstance.doResourceOperations(map);
        } catch (BuildException e) {
            if (!copyInstance.failonerror) {
                if (!copyInstance.quiet) {
                    copyInstance.log("Warning: " + copyInstance.getMessage(e), Project.MSG_ERR);
                }
            } else {
                throw e;
            }
        }
    }
}