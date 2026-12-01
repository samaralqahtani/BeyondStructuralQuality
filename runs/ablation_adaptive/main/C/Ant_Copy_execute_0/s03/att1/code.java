public void execute() throws BuildException {
    File savedFile = file;
    File savedDestFile = destFile;
    File savedDestDir = destDir;
    ResourceCollection savedRc = checkResourceCollection();

    try {
        validateAttributes();
        copySingleFile();
        handleResourceCollections();
    } finally {
        cleanup(savedFile, savedDestFile, savedDestDir, savedRc);
    }
}

private ResourceCollection checkResourceCollection() {
    if (file == null && destFile != null && rcs.size() == 1) {
        return (ResourceCollection) rcs.elementAt(0);
    }
    return null;
}

private void validateAttributes() throws BuildException {
    try {
        validateAttributes();
    } catch (BuildException e) {
        if (failonerror || !getMessage(e).equals(MSG_WHEN_COPYING_EMPTY_RC_TO_FILE)) {
            throw e;
        } else {
            log("Warning: " + getMessage(e), Project.MSG_ERR);
        }
    }
}

private void handleResourceCollections() {
    HashMap filesByBasedir = new HashMap();
    HashMap dirsByBasedir = new HashMap();
    HashSet baseDirs = new HashSet();
    ArrayList nonFileResources = new ArrayList();

    processResourceCollections(filesByBasedir, dirsByBasedir, baseDirs, nonFileResources);
    iterateOverBaseDirs(baseDirs, dirsByBasedir, filesByBasedir);
    performFileOperations();
    handleNonFileResources(nonFileResources);
}

private void processResourceCollections(HashMap filesByBasedir, HashMap dirsByBasedir, HashSet baseDirs, ArrayList nonFileResources) {
    final int size = rcs.size();
    for (int i = 0; i < size; i++) {
        ResourceCollection rc = (ResourceCollection) rcs.elementAt(i);
        if (rc instanceof FileSet && rc.isFilesystemOnly()) {
            processFileSet(filesByBasedir, dirsByBasedir, baseDirs, (FileSet) rc);
        } else {
            processNonFileSetResources(filesByBasedir, dirsByBasedir, baseDirs, nonFileResources, rc);
        }
    }
}

private void processFileSet(HashMap filesByBasedir, HashMap dirsByBasedir, HashSet baseDirs, FileSet fs) {
    // implementation omitted for brevity
}

private void processNonFileSetResources(HashMap filesByBasedir, HashMap dirsByBasedir, HashSet baseDirs, ArrayList nonFileResources, ResourceCollection rc) {
    // implementation omitted for brevity
}

private void performFileOperations() {
    try {
        doFileOperations();
    } catch (BuildException e) {
        if (!failonerror) {
            if (!quiet) {
                log("Warning: " + getMessage(e), Project.MSG_ERR);
            }
        } else {
            throw e;
        }
    }
}

private void handleNonFileResources(ArrayList nonFileResources) {
    if (nonFileResources.size() > 0 || singleResource != null) {
        Resource[] nonFiles = (Resource[]) nonFileResources.toArray(new Resource[nonFileResources.size()]);
        Map map = scan(nonFiles, destDir);
        if (singleResource != null) {
            map.put(singleResource, new String[]{destFile.getAbsolutePath()});
        }
        performResourceOperations(map);
    }
}

private void performResourceOperations(Map map) {
    try {
        doResourceOperations(map);
    } catch (BuildException e) {
        if (!failonerror) {
            if (!quiet) {
                log("Warning: " + getMessage(e), Project.MSG_ERR);
            }
        } else {
            throw e;
        }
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