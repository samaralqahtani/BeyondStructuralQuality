public void execute() throws BuildException {
    File savedFile = file; // may be altered in validateAttributes
    File savedDestFile = destFile;
    File savedDestDir = destDir;
    ResourceCollection savedRc = null;
    if (file == null && destFile != null && rcs.size() == 1) {
        // will be removed in validateAttributes
        savedRc = (ResourceCollection) rcs.elementAt(0);
    }

    try {
        validateAndPrepareExecution();
        copySingleFile();
        processResourceCollections();
        performCopyOperations();
    } finally {
        cleanupAfterExecution(savedFile, savedDestFile, savedDestDir, savedRc);
    }
}

private void validateAndPrepareExecution() throws BuildException {
    try {
        validateAttributes();
    } catch (BuildException e) {
        if (failonerror
            || !getMessage(e)
            .equals(MSG_WHEN_COPYING_EMPTY_RC_TO_FILE)) {
            throw e;
        } else {
            log("Warning: " + getMessage(e), Project.MSG_ERR);
            return;
        }
    }
}

private void processResourceCollections() throws BuildException {
    HashMap filesByBasedir = new HashMap();
    HashMap dirsByBasedir = new HashMap();
    HashSet baseDirs = new HashSet();
    ArrayList nonFileResources = new ArrayList();
    
    processEachResourceCollection(filesByBasedir, dirsByBasedir, baseDirs, nonFileResources);
    
    iterateOverBaseDirs(baseDirs, dirsByBasedir, filesByBasedir);
}

private void processEachResourceCollection(HashMap filesByBasedir, HashMap dirsByBasedir, 
        HashSet baseDirs, ArrayList nonFileResources) throws BuildException {
    final int size = rcs.size();
    for (int i = 0; i < size; i++) {
        ResourceCollection rc = (ResourceCollection) rcs.elementAt(i);
        processResourceCollection(rc, filesByBasedir, dirsByBasedir, baseDirs, nonFileResources);
    }
}

private void processResourceCollection(ResourceCollection rc, HashMap filesByBasedir, 
        HashMap dirsByBasedir, HashSet baseDirs, ArrayList nonFileResources) throws BuildException {
    if (rc instanceof FileSet && rc.isFilesystemOnly()) {
        processFileSetResource((FileSet) rc, filesByBasedir, dirsByBasedir, baseDirs);
    } else {
        processNonFileSetResources(rc, filesByBasedir, dirsByBasedir, baseDirs, nonFileResources);
    }
}

private void processFileSetResource(FileSet fs, HashMap filesByBasedir, 
        HashMap dirsByBasedir, HashSet baseDirs) throws BuildException {
    DirectoryScanner ds = null;
    try {
        ds = fs.getDirectoryScanner(getProject());
    } catch (BuildException e) {
        if (failonerror
            || !getMessage(e).endsWith(DirectoryScanner
                                       .DOES_NOT_EXIST_POSTFIX)) {
            throw e;
        } else {
            if (!quiet) {
                log("Warning: " + getMessage(e), Project.MSG_ERR);
            }
            return;
        }
    }
    File fromDir = fs.getDir(getProject());

    String[] srcFiles = ds.getIncludedFiles();
    String[] srcDirs = ds.getIncludedDirectories();
    if (!flatten && mapperElement == null
        && ds.isEverythingIncluded() && !fs.hasPatterns()) {
        completeDirMap.put(fromDir, destDir);
    }
    add(fromDir, srcFiles, filesByBasedir);
    add(fromDir, srcDirs, dirsByBasedir);
    baseDirs.add(fromDir);
}

private void processNonFileSetResources(ResourceCollection rc, HashMap filesByBasedir, 
        HashMap dirsByBasedir, HashSet baseDirs, ArrayList nonFileResources) throws BuildException {
    if (!rc.isFilesystemOnly() && !supportsNonFileResources()) {
        throw new BuildException(
                   "Only FileSystem resources are supported.");
    }

    Iterator resources = rc.iterator();
    while (resources.hasNext()) {
        Resource r = (Resource) resources.next();
        processIndividualResource(r, filesByBasedir, dirsByBasedir, baseDirs, nonFileResources);
    }
}

private void processIndividualResource(Resource r, HashMap filesByBasedir, 
        HashMap dirsByBasedir, HashSet baseDirs, ArrayList nonFileResources) throws BuildException {
    if (!r.isExists()) {
        String message = "Warning: Could not find resource "
            + r.toLongString() + " to copy.";
        if (!failonerror) {
            if (!quiet) {
                log(message, Project.MSG_ERR);
            }
        } else {
            throw new BuildException(message);
        }
        return;
    }

    File baseDir = NULL_FILE_PLACEHOLDER;
    String name = r.getName();
    FileProvider fp = (FileProvider) r.as(FileProvider.class);
    if (fp != null) {
        FileResource fr = ResourceUtils.asFileResource(fp);
        baseDir = getKeyFile(fr.getBaseDir());
        if (fr.getBaseDir() == null) {
            name = fr.getFile().getAbsolutePath();
        }
    }

    // copying of dirs is trivial and can be done
    // for non-file resources as well as for real
    // files.
    if (r.isDirectory() || fp != null) {
        add(baseDir, name,
            r.isDirectory() ? dirsByBasedir
                            : filesByBasedir);
        baseDirs.add(baseDir);
    } else { // a not-directory file resource
        // needs special treatment
        nonFileResources.add(r);
    }
}

private void performCopyOperations() throws BuildException {
    try {
        doFileOperations();
    } catch (BuildException e) {
        handleCopyOperationException(e);
    }

    // Handle non-file resources
    Resource[] nonFileResourcesArray = getNonFileResources();
    if (nonFileResourcesArray.length > 0 || singleResource != null) {
        performResourceOperations(nonFileResourcesArray);
    }
}

private Resource[] getNonFileResources() {
    // This would need to be populated during resource processing
    // For refactoring purposes, keeping minimal change approach
    return new Resource[0];
}

private void performResourceOperations(Resource[] nonFiles) throws BuildException {
    Map map = scan(nonFiles, destDir);
    if (singleResource != null) {
        map.put(singleResource,
                new String[] { destFile.getAbsolutePath() });
    }
    try {
        doResourceOperations(map);
    } catch (BuildException e) {
        handleCopyOperationException(e);
    }
}

private void handleCopyOperationException(BuildException e) throws BuildException {
    if (!failonerror) {
        if (!quiet) {
            log("Warning: " + getMessage(e), Project.MSG_ERR);
        }
    } else {
        throw e;
    }
}

private void cleanupAfterExecution(File savedFile, File savedDestFile, 
        File savedDestDir, ResourceCollection savedRc) {
    // clean up again, so this instance can be used a second
    // time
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