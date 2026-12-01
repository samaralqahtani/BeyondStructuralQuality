public void execute() throws BuildException {
    File savedFile = file;
    File savedDestFile = destFile;
    File savedDestDir = destDir;
    ResourceCollection savedRc = getSavedResourceCollection();

    try {
        if (!validateAndHandleErrors()) {
            return;
        }

        copySingleFile();
        processResourceCollections();
        doCopyOperations();
        
    } finally {
        cleanupResources(savedFile, savedDestFile, savedDestDir, savedRc);
    }
}

private ResourceCollection getSavedResourceCollection() {
    if (file == null && destFile != null && rcs.size() == 1) {
        return (ResourceCollection) rcs.elementAt(0);
    }
    return null;
}

private boolean validateAndHandleErrors() throws BuildException {
    try {
        validateAttributes();
        return true;
    } catch (BuildException e) {
        if (shouldFailOnError(e)) {
            throw e;
        } else {
            logWarning(e);
            return false;
        }
    }
}

private boolean shouldFailOnError(BuildException e) {
    return failonerror || !getMessage(e).equals(MSG_WHEN_COPYING_EMPTY_RC_TO_FILE);
}

private void logWarning(BuildException e) {
    log("Warning: " + getMessage(e), Project.MSG_ERR);
}

private void processResourceCollections() throws BuildException {
    ResourceCollectionProcessor processor = new ResourceCollectionProcessor(this);
    processor.processResourceCollections(rcs);
    iterateOverBaseDirs(processor.getBaseDirs(), processor.getDirsByBasedir(), processor.getFilesByBasedir());
    
    if (processor.hasNonFileResources() || singleResource != null) {
        handleNonFileResources(processor.getNonFileResources());
    }
}

private void handleNonFileResources(ArrayList nonFileResources) throws BuildException {
    Resource[] nonFiles = (Resource[]) nonFileResources.toArray(new Resource[nonFileResources.size()]);
    Map map = scan(nonFiles, destDir);
    
    if (singleResource != null) {
        map.put(singleResource, new String[] { destFile.getAbsolutePath() });
    }
    
    try {
        doResourceOperations(map);
    } catch (BuildException e) {
        handleResourceOperationError(e);
    }
}

private void handleResourceOperationError(BuildException e) throws BuildException {
    if (failonerror) {
        throw e;
    } else if (!quiet) {
        log("Warning: " + getMessage(e), Project.MSG_ERR);
    }
}

private void doCopyOperations() throws BuildException {
    try {
        doFileOperations();
    } catch (BuildException e) {
        if (failonerror) {
            throw e;
        } else if (!quiet) {
            log("Warning: " + getMessage(e), Project.MSG_ERR);
        }
    }
}

private void cleanupResources(File savedFile, File savedDestFile, File savedDestDir, ResourceCollection savedRc) {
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
    private CopyTask parent;
    private HashMap filesByBasedir = new HashMap();
    private HashMap dirsByBasedir = new HashMap();
    private HashSet baseDirs = new HashSet();
    private ArrayList nonFileResources = new ArrayList();

    public ResourceCollectionProcessor(CopyTask parent) {
        this.parent = parent;
    }

    public void processResourceCollections(Vector rcs) throws BuildException {
        for (int i = 0; i < rcs.size(); i++) {
            ResourceCollection rc = (ResourceCollection) rcs.elementAt(i);
            processResourceCollection(rc);
        }
    }

    private void processResourceCollection(ResourceCollection rc) throws BuildException {
        if (isOptimizableFileSet(rc)) {
            processFileSet((FileSet) rc);
        } else {
            processGenericResourceCollection(rc);
        }
    }

    private boolean isOptimizableFileSet(ResourceCollection rc) {
        return rc instanceof FileSet && rc.isFilesystemOnly();
    }

    private void processFileSet(FileSet fs) throws BuildException {
        try {
            DirectoryScanner ds = fs.getDirectoryScanner(parent.getProject());
            File fromDir = fs.getDir(parent.getProject());
            String[] srcFiles = ds.getIncludedFiles();
            String[] srcDirs = ds.getIncludedDirectories();
            
            if (parent.shouldOptimizeDirectoryCopy(ds, fs)) {
                parent.completeDirMap.put(fromDir, parent.destDir);
            }
            
            add(fromDir, srcFiles, filesByBasedir);
            add(fromDir, srcDirs, dirsByBasedir);
            baseDirs.add(fromDir);
            
        } catch (BuildException e) {
            handleFileSetError(fs, e);
        }
    }

    private void handleFileSetError(FileSet fs, BuildException e) throws BuildException {
        if (parent.failonerror || !parent.getMessage(e).endsWith(DirectoryScanner.DOES_NOT_EXIST_POSTFIX)) {
            throw e;
        } else if (!parent.quiet) {
            parent.log("Warning: " + parent.getMessage(e), Project.MSG_ERR);
        }
    }

    private void processGenericResourceCollection(ResourceCollection rc) throws BuildException {
        if (!rc.isFilesystemOnly() && !parent.supportsNonFileResources()) {
            throw new BuildException("Only FileSystem resources are supported.");
        }

        Iterator resources = rc.iterator();
        while (resources.hasNext()) {
            processResource((Resource) resources.next());
        }
    }

    private void processResource(Resource r) throws BuildException {
        if (!r.isExists()) {
            handleMissingResource(r);
            return;
        }

        File baseDir = parent.NULL_FILE_PLACEHOLDER;
        String name = r.getName();
        FileProvider fp = (FileProvider) r.as(FileProvider.class);
        
        if (fp != null) {
            FileResource fr = ResourceUtils.asFileResource(fp);
            baseDir = parent.getKeyFile(fr.getBaseDir());
            if (fr.getBaseDir() == null) {
                name = fr.getFile().getAbsolutePath();
            }
        }

        if (r.isDirectory() || fp != null) {
            add(baseDir, name, r.isDirectory() ? dirsByBasedir : filesByBasedir);
            baseDirs.add(baseDir);
        } else {
            nonFileResources.add(r);
        }
    }

    private void handleMissingResource(Resource r) throws BuildException {
        String message = "Warning: Could not find resource " + r.toLongString() + " to copy.";
        if (parent.failonerror) {
            throw new BuildException(message);
        } else if (!parent.quiet) {
            parent.log(message, Project.MSG_ERR);
        }
    }

    private void add(File baseDir, String name, Map targetMap) {
        // Implementation would mirror the original add method
    }

    // Getters for processed data
    public HashSet getBaseDirs() { return baseDirs; }
    public HashMap getFilesByBasedir() { return filesByBasedir; }
    public HashMap getDirsByBasedir() { return dirsByBasedir; }
    public ArrayList getNonFileResources() { return nonFileResources; }
    public boolean hasNonFileResources() { return nonFileResources.size() > 0; }
}