public void execute() throws BuildException {
    File savedFile = file;
    File savedDestFile = destFile;
    File savedDestDir = destDir;
    ResourceCollection savedRc = prepareForExecution();

    try {
        validateAndHandleAttributes();
        copySingleFile();
        processResourceCollections();
        performFileOperations();
        handleNonFileResources();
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
        if (failonerror || !getMessage(e).equals(MSG_WHEN_COPYING_EMPTY_RC_TO_FILE)) {
            throw e;
        } else {
            log("Warning: " + getMessage(e), Project.MSG_ERR);
        }
    }
}

private void processResourceCollections() throws BuildException {
    Map<File, List<String>> filesByBasedir = new HashMap<>();
    Map<File, List<String>> dirsByBasedir = new HashMap<>();
    Set<File> baseDirs = new HashSet<>();
    List<Resource> nonFileResources = new ArrayList<>();

    for (ResourceCollection rc : rcs) {
        if (rc instanceof FileSet && rc.isFilesystemOnly()) {
            processFileSet((FileSet) rc, filesByBasedir, dirsByBasedir, baseDirs);
        } else {
            processNonFileSet(rc, filesByBasedir, dirsByBasedir, baseDirs, nonFileResources);
        }
    }

    iterateOverBaseDirs(baseDirs, dirsByBasedir, filesByBasedir);
}

private void processFileSet(FileSet fs, Map<File, List<String>> filesByBasedir,
                            Map<File, List<String>> dirsByBasedir, Set<File> baseDirs) throws BuildException {
    DirectoryScanner ds = getDirectoryScanner(fs);
    File fromDir = fs.getDir(getProject());

    String[] srcFiles = ds.getIncludedFiles();
    String[] srcDirs = ds.getIncludedDirectories();
    if (!flatten && mapperElement == null && ds.isEverythingIncluded() && !fs.hasPatterns()) {
        completeDirMap.put(fromDir, destDir);
    }
    add(fromDir, srcFiles, filesByBasedir);
    add(fromDir, srcDirs, dirsByBasedir);
    baseDirs.add(fromDir);
}

private DirectoryScanner getDirectoryScanner(FileSet fs) throws BuildException {
    try {
        return fs.getDirectoryScanner(getProject());
    } catch (BuildException e) {
        handleDirectoryScannerException(e);
        return null;
    }
}

private void handleDirectoryScannerException(BuildException e) throws BuildException {
    if (failonerror || !getMessage(e).endsWith(DirectoryScanner.DOES_NOT_EXIST_POSTFIX)) {
        throw e;
    } else if (!quiet) {
        log("Warning: " + getMessage(e), Project.MSG_ERR);
    }
}

private void processNonFileSet(ResourceCollection rc, Map<File, List<String>> filesByBasedir,
                               Map<File, List<String>> dirsByBasedir, Set<File> baseDirs,
                               List<Resource> nonFileResources) throws BuildException {
    if (!rc.isFilesystemOnly() && !supportsNonFileResources()) {
        throw new BuildException("Only FileSystem resources are supported.");
    }

    for (Resource r : rc) {
        processResource(r, filesByBasedir, dirsByBasedir, baseDirs, nonFileResources);
    }
}

private void processResource(Resource r, Map<File, List<String>> filesByBasedir,
                             Map<File, List<String>> dirsByBasedir, Set<File> baseDirs,
                             List<Resource> nonFileResources) throws BuildException {
    if (!r.isExists()) {
        handleMissingResource(r);
        return;
    }

    File baseDir = NULL_FILE_PLACEHOLDER;
    String name = r.getName();
    FileProvider fp = r.as(FileProvider.class);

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

private void handleMissingResource(Resource r) throws BuildException {
    String message = "Warning: Could not find resource " + r.toLongString() + " to copy.";
    if (failonerror) {
        throw new BuildException(message);
    } else if (!quiet) {
        log(message, Project.MSG_ERR);
    }
}

private void performFileOperations() throws BuildException {
    try {
        doFileOperations();
    } catch (BuildException e) {
        handleFileOperationException(e);
    }
}

private void handleFileOperationException(BuildException e) throws BuildException {
    if (failonerror) {
        throw e;
    } else if (!quiet) {
        log("Warning: " + getMessage(e), Project.MSG_ERR);
    }
}

private void handleNonFileResources() throws BuildException {
    if (nonFileResources.isEmpty() && singleResource == null) {
        return;
    }

    Resource[] nonFiles = nonFileResources.toArray(new Resource[0]);
    Map<Resource, String[]> map = scan(nonFiles, destDir);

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