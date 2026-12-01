public void execute() throws BuildException {
    File savedFile = file;
    File savedDestFile = destFile;
    File savedDestDir = destDir;
    ResourceCollection savedRc = getSingleResourceCollection();

    try {
        validateAttributes();
        copySingleFile();
        handleResourceCollections();
    } catch (BuildException e) {
        handleBuildException(e);
    } finally {
        cleanup(savedFile, savedDestFile, savedDestDir, savedRc);
    }
}

private ResourceCollection getSingleResourceCollection() {
    if (file == null && destFile != null && rcs.size() == 1) {
        return (ResourceCollection) rcs.elementAt(0);
    }
    return null;
}

private void handleResourceCollections() {
    HashMap filesByBasedir = new HashMap();
    HashMap dirsByBasedir = new HashMap();
    HashSet baseDirs = new HashSet();
    ArrayList nonFileResources = new ArrayList();
    final int size = rcs.size();
    for (int i = 0; i < size; i++) {
        ResourceCollection rc = (ResourceCollection) rcs.elementAt(i);
        if (rc instanceof FileSet && rc.isFilesystemOnly()) {
            handleFileSet(rc, filesByBasedir, dirsByBasedir, baseDirs);
        } else {
            handleNonFileSet(rc, filesByBasedir, dirsByBasedir, baseDirs, nonFileResources);
        }
    }
    iterateOverBaseDirs(baseDirs, dirsByBasedir, filesByBasedir);
    performFileOperations();
    if (nonFileResources.size() > 0 || singleResource != null) {
        performNonFileResourceOperations(nonFileResources);
    }
}

private void handleFileSet(ResourceCollection rc, HashMap filesByBasedir, HashMap dirsByBasedir, HashSet baseDirs) {
    // logic for handling FileSet
}

private void handleNonFileSet(ResourceCollection rc, HashMap filesByBasedir, HashMap dirsByBasedir, HashSet baseDirs, ArrayList nonFileResources) {
    // logic for handling non-FileSet
}

private void performFileOperations() {
    try {
        doFileOperations();
    } catch (BuildException e) {
        handleBuildException(e);
    }
}

private void performNonFileResourceOperations(ArrayList nonFileResources) {
    Resource[] nonFiles = (Resource[]) nonFileResources.toArray(new Resource[nonFileResources.size()]);
    Map map = scan(nonFiles, destDir);
    if (singleResource != null) {
        map.put(singleResource, new String[] { destFile.getAbsolutePath() });
    }
    try {
        doResourceOperations(map);
    } catch (BuildException e) {
        handleBuildException(e);
    }
}

private void handleBuildException(BuildException e) {
    if (!failonerror || !getMessage(e).equals(MSG_WHEN_COPYING_EMPTY_RC_TO_FILE)) {
        throw e;
    } else {
        log("Warning: " + getMessage(e), Project.MSG_ERR);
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