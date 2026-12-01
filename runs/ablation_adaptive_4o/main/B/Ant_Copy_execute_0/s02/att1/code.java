public void execute() throws BuildException {
    File savedFile = file;
    File savedDestFile = destFile;
    File savedDestDir = destDir;
    ResourceCollection savedRc = prepareForExecution();

    try {
        validateAndHandleAttributes();
        copySingleFile();
        processResourceCollections();
    } finally {
        cleanupAfterExecution(savedFile, savedDestFile, savedDestDir, savedRc);
    }
}

private ResourceCollection prepareForExecution() {
    if (file == null && destFile != null && rcs.size() == 1) {
        return (ResourceCollection) rcs.elementAt(0);
    }
    return null;
}

private void validateAndHandleAttributes() throws BuildException {
    try {
        validateAttributes();
    } catch (BuildException e) {
        handleValidationException(e);
    }
}

private void handleValidationException(BuildException e) throws BuildException {
    if (failonerror || !getMessage(e).equals(MSG_WHEN_COPYING_EMPTY_RC_TO_FILE)) {
        throw e;
    } else {
        log("Warning: " + getMessage(e), Project.MSG_ERR);
    }
}

private void processResourceCollections() throws BuildException {
    Map filesByBasedir = new HashMap();
    Map dirsByBasedir = new HashMap();
    HashSet baseDirs = new HashSet();
    List nonFileResources = new ArrayList();

    categorizeResources(filesByBasedir, dirsByBasedir, baseDirs, nonFileResources);
    iterateOverBaseDirs(baseDirs, dirsByBasedir, filesByBasedir);
    performFileOperations();
    handleNonFileResources(nonFileResources);
}

private void categorizeResources(Map filesByBasedir, Map dirsByBasedir, HashSet baseDirs, List nonFileResources) throws BuildException {
    for (int i = 0; i < rcs.size(); i++) {
        ResourceCollection rc = (ResourceCollection) rcs.elementAt(i);
        if (rc instanceof FileSet && rc.isFilesystemOnly()) {
            processFileSet((FileSet) rc, filesByBasedir, dirsByBasedir, baseDirs);
        } else {
            processNonFileSet(rc, filesByBasedir, dirsByBasedir, baseDirs, nonFileResources);
        }
    }
}

private void processFileSet(FileSet fs, Map filesByBasedir, Map dirsByBasedir, HashSet baseDirs) throws BuildException {
    DirectoryScanner ds = getDirectoryScanner(fs);
    if (ds == null) return;

    File fromDir = fs.getDir(getProject());
    String[] srcFiles = ds.getIncludedFiles();
    String[] srcDirs = ds.getIncludedDirectories();

    if (shouldOptimizeDirectoryCopy(fs, ds)) {
        completeDirMap.put(fromDir, destDir);
    }
    add(fromDir, srcFiles, filesByBasedir);
    add(fromDir, srcDirs, dirsByBasedir);
    baseDirs.add(fromDir);
}

private DirectoryScanner getDirectoryScanner(FileSet fs) {
    try {
        return fs.getDirectoryScanner(getProject());
    } catch (BuildException e) {
        handleDirectoryScannerException(e);
        return null;
    }
}

private void handleDirectoryScannerException(BuildException e) {
    if (failonerror || !getMessage(e).endsWith(DirectoryScanner.DOES_NOT_EXIST_POSTFIX)) {
        throw e;
    } else if (!quiet) {
        log("Warning: " + getMessage(e), Project.MSG_ERR);
    }
}

private boolean shouldOptimizeDirectoryCopy(FileSet fs, DirectoryScanner ds) {
    return !flatten && mapperElement == null && ds.isEverythingIncluded() && !fs.hasPatterns();
}

private void processNonFileSet(ResourceCollection rc, Map filesByBasedir, Map dirsByBasedir, HashSet baseDirs, List nonFileResources) throws BuildException {
    if (!rc.isFilesystemOnly() && !supportsNonFileResources()) {
        throw new BuildException("Only FileSystem resources are supported.");
    }

    for (Iterator resources = rc.iterator(); resources.hasNext(); ) {
        Resource r = (Resource) resources.next();
        processResource(r, filesByBasedir, dirsByBasedir, baseDirs, nonFileResources);
    }
}

private void processResource(Resource r, Map filesByBasedir, Map dirsByBasedir, HashSet baseDirs, List nonFileResources) {
    if (!r.isExists()) {
        handleMissingResource(r);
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

    if (r.isDirectory() || fp != null) {
        add(baseDir, name, r.isDirectory() ? dirsByBasedir : filesByBasedir);
        baseDirs.add(baseDir);
    } else {
        nonFileResources.add(r);
    }
}

private void handleMissingResource(Resource r) {
    String message = "Warning: Could not find resource " + r.toLongString() + " to copy.";
    if (!failonerror) {
        if (!quiet) {
            log(message, Project.MSG_ERR);
        }
    } else {
        throw new BuildException(message);
    }
}

private void performFileOperations() {
    try {
        doFileOperations();
    } catch (BuildException e) {
        handleFileOperationException(e);
    }
}

private void handleFileOperationException(BuildException e) {
    if (!failonerror) {
        if (!quiet) {
            log("Warning: " + getMessage(e), Project.MSG_ERR);
        }
    } else {
        throw e;
    }
}

private void handleNonFileResources(List nonFileResources) {
    if (nonFileResources.isEmpty() && singleResource == null) return;

    Resource[] nonFiles = (Resource[]) nonFileResources.toArray(new Resource[0]);
    Map map = scan(nonFiles, destDir);

    if (singleResource != null) {
        map.put(singleResource, new String[]{destFile.getAbsolutePath()});
    }

    try {
        doResourceOperations(map);
    } catch (BuildException e) {
        handleFileOperationException(e);
    }
}

private void cleanupAfterExecution(File savedFile, File savedDestFile, File savedDestDir, ResourceCollection savedRc) {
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