public void execute() throws BuildException {
    File savedFile = file; // may be altered in validateAttributes
    File savedDestFile = destFile;
    File savedDestDir = destDir;
    ResourceCollection savedRc = getResourceToSave();
    
    try {
        validateAndCopy();
        processResourceCollections();
        performCopyOperations();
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
    copySingleFile();
}

private boolean shouldFailOnError(BuildException e) {
    return failonerror || !getMessage(e).equals(MSG_WHEN_COPYING_EMPTY_RC_TO_FILE);
}

private void processResourceCollections() throws BuildException {
    ResourceCollectionProcessor processor = new ResourceCollectionProcessor(this);
    processor.processResourceCollections(rcs);
    iterateOverBaseDirs(processor.getBaseDirs(), processor.getDirsByBasedir(), processor.getFilesByBasedir());
}

private void performCopyOperations() {
    try {
        doFileOperations();
    } catch (BuildException e) {
        handleCopyException(e);
    }
    
    ResourceCollectionProcessor processor = new ResourceCollectionProcessor(this);
    List nonFileResources = processor.getNonFileResources();
    
    if (nonFileResources.size() > 0 || singleResource != null) {
        performResourceOperations(nonFileResources);
    }
}

private void performResourceOperations(List nonFileResources) {
    Resource[] nonFiles = (Resource[]) nonFileResources.toArray(new Resource[nonFileResources.size()]);
    Map map = scan(nonFiles, destDir);
    
    if (singleResource != null) {
        map.put(singleResource, new String[] { destFile.getAbsolutePath() });
    }
    
    try {
        doResourceOperations(map);
    } catch (BuildException e) {
        handleCopyException(e);
    }
}

private void handleCopyException(BuildException e) {
    if (!failonerror) {
        if (!quiet) {
            log("Warning: " + getMessage(e), Project.MSG_ERR);
        }
    } else {
        throw e;
    }
}

private void cleanup(File savedFile, File savedDestFile, File savedDestDir, ResourceCollection savedRc) {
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
    private ArrayList nonFileResources = new ArrayList();
    
    public ResourceCollectionProcessor(Copy copyInstance) {
        this.copyInstance = copyInstance;
    }
    
    public void processResourceCollections(Vector rcs) throws BuildException {
        final int size = rcs.size();
        for (int i = 0; i < size; i++) {
            ResourceCollection rc = (ResourceCollection) rcs.elementAt(i);
            processResourceCollection(rc);
        }
    }
    
    private void processResourceCollection(ResourceCollection rc) throws BuildException {
        if (isFileSetWithFileSystemOnly(rc)) {
            processFileSet((FileSet) rc);
        } else {
            processNonFileSetResources(rc);
        }
    }
    
    private boolean isFileSetWithFileSystemOnly(ResourceCollection rc) {
        return rc instanceof FileSet && rc.isFilesystemOnly();
    }
    
    private void processFileSet(FileSet fs) throws BuildException {
        DirectoryScanner ds = null;
        try {
            ds = fs.getDirectoryScanner(copyInstance.getProject());
        } catch (BuildException e) {
            handleDirectoryScannerException(e);
            return;
        }
        
        File fromDir = fs.getDir(copyInstance.getProject());
        String[] srcFiles = ds.getIncludedFiles();
        String[] srcDirs = ds.getIncludedDirectories();
        
        if (shouldMapCompleteDirectory(fs, ds)) {
            copyInstance.completeDirMap.put(fromDir, copyInstance.destDir);
        }
        
        add(fromDir, srcFiles, filesByBasedir);
        add(fromDir, srcDirs, dirsByBasedir);
        baseDirs.add(fromDir);
    }
    
    private boolean shouldMapCompleteDirectory(FileSet fs, DirectoryScanner ds) {
        return !copyInstance.flatten && copyInstance.mapperElement == null
            && ds.isEverythingIncluded() && !fs.hasPatterns();
    }
    
    private void handleDirectoryScannerException(BuildException e) throws BuildException {
        if (copyInstance.failonerror
            || !copyInstance.getMessage(e).endsWith(DirectoryScanner.DOES_NOT_EXIST_POSTFIX)) {
            throw e;
        } else {
            if (!copyInstance.quiet) {
                copyInstance.log("Warning: " + copyInstance.getMessage(e), Project.MSG_ERR);
            }
        }
    }
    
    private void processNonFileSetResources(ResourceCollection rc) throws BuildException {
        if (!rc.isFilesystemOnly() && !copyInstance.supportsNonFileResources()) {
            throw new BuildException("Only FileSystem resources are supported.");
        }
        
        Iterator resources = rc.iterator();
        while (resources.hasNext()) {
            Resource r = (Resource) resources.next();
            processResource(r);
        }
    }
    
    private void processResource(Resource r) throws BuildException {
        if (!r.isExists()) {
            handleMissingResource(r);
            return;
        }
        
        File baseDir = Copy.NULL_FILE_PLACEHOLDER;
        String name = r.getName();
        FileProvider fp = (FileProvider) r.as(FileProvider.class);
        
        if (fp != null) {
            FileResource fr = ResourceUtils.asFileResource(fp);
            baseDir = Copy.getKeyFile(fr.getBaseDir());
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
        if (!copyInstance.failonerror) {
            if (!copyInstance.quiet) {
                copyInstance.log(message, Project.MSG_ERR);
            }
        } else {
            throw new BuildException(message);
        }
    }
    
    private static void add(File baseDir, String[] names, Map map) {
        List list = (List) map.get(baseDir);
        if (list == null) {
            list = new ArrayList();
            map.put(baseDir, list);
        }
        for (int i = 0; i < names.length; i++) {
            list.add(names[i]);
        }
    }
    
    private static void add(File baseDir, String name, Map map) {
        List list = (List) map.get(baseDir);
        if (list == null) {
            list = new ArrayList();
            map.put(baseDir, list);
        }
        list.add(name);
    }
    
    public HashSet getBaseDirs() {
        return baseDirs;
    }
    
    public HashMap getFilesByBasedir() {
        return filesByBasedir;
    }
    
    public HashMap getDirsByBasedir() {
        return dirsByBasedir;
    }
    
    public ArrayList getNonFileResources() {
        return nonFileResources;
    }
}