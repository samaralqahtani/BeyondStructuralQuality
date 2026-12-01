public void execute() throws BuildException {
    File savedFile = file;
    File savedDestFile = destFile;
    File savedDestDir = destDir;
    ResourceCollection savedRc = getSingleResourceCollection();

    try {
        validateAttributesWithFailOnError();

        copySingleFile();

        Map<File, List<String>> filesByBasedir = new HashMap<>();
        Map<File, List<String>> dirsByBasedir = new HashMap<>();
        Set<File> baseDirs = new HashSet<>();
        List<Resource> nonFileResources = new ArrayList<>();

        for (ResourceCollection rc : rcs) {
            processResourceCollection(rc, filesByBasedir, dirsByBasedir, baseDirs, nonFileResources);
        }

        iterateOverBaseDirs(baseDirs, dirsByBasedir, filesByBasedir);

        doFileOperationsWithFailOnError();

        processNonFileResources(nonFileResources);

    } finally {
        cleanup(savedFile, savedDestFile, savedDestDir, savedRc);
    }
}

private ResourceCollection getSingleResourceCollection() {
    if (file == null && destFile != null && rcs.size() == 1) {
        return rcs.elementAt(0);
    }
    return null;
}

private void validateAttributesWithFailOnError() throws BuildException {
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

private void processResourceCollection(ResourceCollection rc, Map<File, List<String>> filesByBasedir,
                                       Map<File, List<String>> dirsByBasedir, Set<File> baseDirs,
                                       List<Resource> nonFileResources) throws BuildException {
    if (rc instanceof FileSet && rc.isFilesystemOnly()) {
        processFileSet((FileSet) rc, filesByBasedir, dirsByBasedir, baseDirs);
    } else {
        processNonFileSet(rc, filesByBasedir, dirsByBasedir, baseDirs, nonFileResources);
    }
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
        if (failonerror || !getMessage(e).endsWith(DirectoryScanner.DOES_NOT_EXIST_POSTFIX)) {
            throw e;
        } else {
            logWarning("Warning: " + getMessage(e));
        }
    }
    return null;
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
        logResourceNotFound(r);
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

private void logResourceNotFound(Resource r) {
    String message = "Warning: Could not find resource " + r.toLongString() + " to copy.";
    if (!failonerror) {
        logWarning(message);
    } else {
        throw new BuildException(message);
    }
}

private void logWarning(String message) {
    if (!quiet) {
        log(message, Project.MSG_ERR);
    }
}

private void doFileOperationsWithFailOnError() {
    try {
        doFileOperations();
    } catch (BuildException e) {
        if (!failonerror) {
            logWarning("Warning: " + getMessage(e));
        } else {
            throw e;
        }
    }
}

private void processNonFileResources(List<Resource> nonFileResources) {
    if (!nonFileResources.isEmpty() || singleResource != null) {
        Map<Resource, String[]> map = scan(nonFileResources.toArray(new Resource[0]), destDir);
        if (singleResource != null) {
            map.put(singleResource, new String[]{destFile.getAbsolutePath()});
        }
        doResourceOperationsWithFailOnError(map);
    }
}

private void doResourceOperationsWithFailOnError(Map<Resource, String[]> map) {
    try {
        doResourceOperations(map);
    } catch (BuildException e) {
        if (!failonerror) {
            logWarning("Warning: " + getMessage(e));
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