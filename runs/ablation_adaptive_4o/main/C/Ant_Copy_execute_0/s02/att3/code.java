public void execute() throws BuildException {
    File savedFile = file;
    File savedDestFile = destFile;
    File savedDestDir = destDir;
    ResourceCollection savedRc = prepareForExecution();

    try {
        validateAndHandleSingleFile();

        Map<File, List<String>> filesByBasedir = new HashMap<>();
        Map<File, List<String>> dirsByBasedir = new HashMap<>();
        HashSet<File> baseDirs = new HashSet<>();
        List<Resource> nonFileResources = new ArrayList<>();

        processResourceCollections(filesByBasedir, dirsByBasedir, baseDirs, nonFileResources);

        iterateOverBaseDirs(baseDirs, dirsByBasedir, filesByBasedir);

        performFileOperations();

        handleNonFileResources(nonFileResources);

    } finally {
        cleanupAfterExecution(savedFile, savedDestFile, savedDestDir, savedRc);
    }
}

private ResourceCollection prepareForExecution() {
    ResourceCollection savedRc = null;
    if (file == null && destFile != null && rcs.size() == 1) {
        savedRc = (ResourceCollection) rcs.elementAt(0);
    }
    return savedRc;
}

private void validateAndHandleSingleFile() throws BuildException {
    try {
        validateAttributes();
    } catch (BuildException e) {
        if (failonerror || !getMessage(e).equals(MSG_WHEN_COPYING_EMPTY_RC_TO_FILE)) {
            throw e;
        } else {
            log("Warning: " + getMessage(e), Project.MSG_ERR);
            return;
        }
    }
    copySingleFile();
}

private void processResourceCollections(Map<File, List<String>> filesByBasedir,
                                        Map<File, List<String>> dirsByBasedir,
                                        HashSet<File> baseDirs,
                                        List<Resource> nonFileResources) throws BuildException {
    for (int i = 0; i < rcs.size(); i++) {
        ResourceCollection rc = (ResourceCollection) rcs.elementAt(i);
        if (rc instanceof FileSet && rc.isFilesystemOnly()) {
            processFileSet((FileSet) rc, filesByBasedir, dirsByBasedir, baseDirs);
        } else {
            processNonFileSet(rc, filesByBasedir, dirsByBasedir, baseDirs, nonFileResources);
        }
    }
}

private void processFileSet(FileSet fs, Map<File, List<String>> filesByBasedir,
                            Map<File, List<String>> dirsByBasedir, HashSet<File> baseDirs) throws BuildException {
    DirectoryScanner ds;
    try {
        ds = fs.getDirectoryScanner(getProject());
    } catch (BuildException e) {
        handleDirectoryScannerException(e);
        return;
    }

    File fromDir = fs.getDir(getProject());
    String[] srcFiles = ds.getIncludedFiles();
    String[] srcDirs = ds.getIncludedDirectories();

    if (!flatten && mapperElement == null && ds.isEverythingIncluded() && !fs.hasPatterns()) {
        completeDirMap.put(fromDir, destDir);
    }
    addToMap(fromDir, srcFiles, filesByBasedir);
    addToMap(fromDir, srcDirs, dirsByBasedir);
    baseDirs.add(fromDir);
}

private void handleDirectoryScannerException(BuildException e) throws BuildException {
    if (failonerror || !getMessage(e).endsWith(DirectoryScanner.DOES_NOT_EXIST_POSTFIX)) {
        throw e;
    } else if (!quiet) {
        log("Warning: " + getMessage(e), Project.MSG_ERR);
    }
}

private void processNonFileSet(ResourceCollection rc, Map<File, List<String>> filesByBasedir,
                               Map<File, List<String>> dirsByBasedir, HashSet<File> baseDirs,
                               List<Resource> nonFileResources) throws BuildException {
    if (!rc.isFilesystemOnly() && !supportsNonFileResources()) {
        throw new BuildException("Only FileSystem resources are supported.");
    }

    for (Iterator<Resource> resources = rc.iterator(); resources.hasNext(); ) {
        Resource r = resources.next();
        processResource(r, filesByBasedir, dirsByBasedir, baseDirs, nonFileResources);
    }
}

private void processResource(Resource r, Map<File, List<String>> filesByBasedir,
                             Map<File, List<String>> dirsByBasedir, HashSet<File> baseDirs,
                             List<Resource> nonFileResources) throws BuildException {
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
        addToMap(baseDir, name, r.isDirectory() ? dirsByBasedir : filesByBasedir);
        baseDirs.add(baseDir);
    } else {
        nonFileResources.add(r);
    }
}

private void handleMissingResource(Resource r) throws BuildException {
    String message = "Warning: Could not find resource " + r.toLongString() + " to copy.";
    if (!failonerror) {
        if (!quiet) {
            log(message, Project.MSG_ERR);
        }
    } else {
        throw new BuildException(message);
    }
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

private void handleNonFileResources(List<Resource> nonFileResources) throws BuildException {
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
        if (!failonerror) {
            if (!quiet) {
                log("Warning: " + getMessage(e), Project.MSG_ERR);
            }
        } else {
            throw e;
        }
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

private void addToMap(File baseDir, String[] names, Map<File, List<String>> map) {
    List<String> list = map.computeIfAbsent(baseDir, k -> new ArrayList<>());
    for (String name : names) {
        list.add(name);
    }
}

private void addToMap(File baseDir, String name, Map<File, List<String>> map) {
    List<String> list = map.computeIfAbsent(baseDir, k -> new ArrayList<>());
    list.add(name);
}