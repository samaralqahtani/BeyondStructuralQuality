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
    ArrayList nonFileResources = collectNonFileResources();
    if (nonFileResources.size() > 0 || singleResource != null) {
        handleNonFileResources(nonFileResources);
    }
}

private ArrayList collectNonFileResources() {
    ArrayList nonFileResources = new ArrayList();
    // Non-file resource collection logic would be moved here from the original method
    return nonFileResources;
}

private void handleNonFileResources(ArrayList nonFileResources) {
    Resource[] nonFiles = (Resource[]) nonFileResources.toArray(new Resource[nonFileResources.size()]);
    Map map = scan(nonFiles, destDir);
    if (singleResource != null) {
        map.put(singleResource, new String[]{destFile.getAbsolutePath()});
    }
    try {
        doResourceOperations(map);
    } catch (BuildException e) {
        handleResourceOperationException(e);
    }
}

private void handleResourceOperationException(BuildException e) {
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
        try {
            DirectoryScanner ds = fs.getDirectoryScanner(project);
            File fromDir = fs.getDir(project);
            String[] srcFiles = ds.getIncludedFiles();
            String[] srcDirs = ds.getIncludedDirectories();
            
            if (shouldMapCompleteDirectory(ds, fs)) {
                copyInstance.completeDirMap.put(fromDir, copyInstance.destDir);
            }
            
            add(fromDir, srcFiles, filesByBasedir);
            add(fromDir, srcDirs, dirsByBasedir);
            baseDirs.add(fromDir);
        } catch (BuildException e) {
            handleFileSetException(e);
        }
    }

    private boolean shouldMapCompleteDirectory(DirectoryScanner ds, FileSet fs) {
        return !copyInstance.flatten && copyInstance.mapperElement == null
                && ds.isEverythingIncluded() && !fs.hasPatterns();
    }

    private void handleFileSetException(BuildException e) throws BuildException {
        if (copyInstance.failonerror || !copyInstance.getMessage(e).endsWith(
                DirectoryScanner.DOES_NOT_EXIST_POSTFIX)) {
            throw e;
        } else {
            if (!copyInstance.quiet) {
                copyInstance.log("Warning: " + copyInstance.getMessage(e), Project.MSG_ERR);
            }
        }
    }

    private void processNonFileSetResources(ResourceCollection rc, Project project) throws BuildException {
        if (!rc.isFilesystemOnly() && !copyInstance.supportsNonFileResources()) {
            throw new BuildException("Only FileSystem resources are supported.");
        }

        Iterator resources = rc.iterator();
        while (resources.hasNext()) {
            Resource r = (Resource) resources.next();
            processResource(r);
        }
    }

    private void processResource(Resource r) {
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
            // Handle non-file resources - this would need to integrate with the outer method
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

    private static void add(File baseDir, String[] names, Map targetMap) {
        Copy.add(baseDir, names, targetMap);
    }

    private static void add(File baseDir, String name, Map targetMap) {
        Copy.add(baseDir, name, targetMap);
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
}