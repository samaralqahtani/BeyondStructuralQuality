public void execute() throws BuildException {
    File savedFile = file; 
    File savedDestFile = destFile;
    File savedDestDir = destDir;
    ResourceCollection savedRc = null;
    if (file == null && destFile != null && rcs.size() == 1) {
        savedRc = (ResourceCollection) rcs.elementAt(0);
    }

    try {
        validateAttributes();
        copySingleFile();
        processResourceCollections();
    } finally {
        cleanup(savedFile, savedDestFile, savedDestDir, savedRc);
    }
}

private void validateAttributes() throws BuildException {
    try {
        validateAttributesInternal();
    } catch (BuildException e) {
        if (failonerror || !getMessage(e).equals(MSG_WHEN_COPYING_EMPTY_RC_TO_FILE)) {
            throw e;
        } else {
            log("Warning: " + getMessage(e), Project.MSG_ERR);
        }
    }
}

private void validateAttributesInternal() throws BuildException {
    // original validation logic here
}

private void processResourceCollections() {
    HashMap filesByBasedir = new HashMap();
    HashMap dirsByBasedir = new HashMap();
    HashSet baseDirs = new HashSet();
    ArrayList nonFileResources = new ArrayList();
    final int size = rcs.size();
    for (int i = 0; i < size; i++) {
        ResourceCollection rc = (ResourceCollection) rcs.elementAt(i);
        if (rc instanceof FileSet && rc.isFilesystemOnly()) {
            processFileSet(rc, filesByBasedir, dirsByBasedir, baseDirs);
        } else {
            processNonFileSet(rc, filesByBasedir, dirsByBasedir, baseDirs, nonFileResources);
        }
    }

    iterateOverBaseDirs(baseDirs, dirsByBasedir, filesByBasedir);
    performFileOperations();
    if (nonFileResources.size() > 0 || singleResource != null) {
        performNonFileResourceOperations(nonFileResources);
    }
}

private void processFileSet(ResourceCollection rc, HashMap filesByBasedir, HashMap dirsByBasedir, HashSet baseDirs) {
    // original logic for processing FileSet here
}

private void processNonFileSet(ResourceCollection rc, HashMap filesByBasedir, HashMap dirsByBasedir, HashSet baseDirs, ArrayList nonFileResources) {
    // original logic for processing non-FileSet resources here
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

private void performNonFileResourceOperations(ArrayList nonFileResources) {
    Resource[] nonFiles = (Resource[]) nonFileResources.toArray(new Resource[nonFileResources.size()]);
    Map map = scan(nonFiles, destDir);
    if (singleResource != null) {
        map.put(singleResource, new String[] { destFile.getAbsolutePath() });
    }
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