public void execute() throws BuildException {
    File savedFile = file;
    File savedDestFile = destFile;
    File savedDestDir = destDir;
    ResourceCollection savedRc = null;

    if (isSingleFileCopy()) {
        savedRc = (ResourceCollection) rcs.elementAt(0);
    }

    try {
        validateAttributesOrFail();

        copySingleFile();

        ResourceCollectionData resourceCollectionData = processResourceCollections();

        iterateOverBaseDirs(resourceCollectionData);

        performFileOperations();

        if (resourceCollectionData.hasNonFileResources() || singleResource != null) {
            performResourceOperations(resourceCollectionData);
        }
    } finally {
        cleanup(savedFile, savedDestFile, savedDestDir, savedRc);
    }
}

private boolean isSingleFileCopy() {
    return file == null && destFile != null && rcs.size() == 1;
}

private void validateAttributesOrFail() throws BuildException {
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

private ResourceCollectionData processResourceCollections() throws BuildException {
    ResourceCollectionData data = new ResourceCollectionData();

    for (int i = 0; i < rcs.size(); i++) {
        ResourceCollection rc = (ResourceCollection) rcs.elementAt(i);

        if (rc instanceof FileSet && rc.isFilesystemOnly()) {
            processFileSet(rc, data);
        } else {
            processNonFileSet(rc, data);
        }
    }

    return data;
}

private void performFileOperations() throws BuildException {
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

private void performResourceOperations(ResourceCollectionData data) throws BuildException {
    Resource[] nonFiles = data.getNonFileResources();
    Map map = scan(nonFiles, destDir);

    if (singleResource != null) {
        map.put(singleResource, new String[]{destFile.getAbsolutePath()});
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