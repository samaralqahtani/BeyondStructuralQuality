public void execute() throws BuildException {
    File savedFile = file;
    File savedDestFile = destFile;
    File savedDestDir = destDir;
    ResourceCollection savedRc = getResourceCollectionToRestore();

    try {
        if (!validateForExecution()) {
            return;
        }

        copySingleFile();

        HashMap filesByBasedir = new HashMap();
        HashMap dirsByBasedir = new HashMap();
        HashSet baseDirs = new HashSet();
        ArrayList nonFileResources = new ArrayList();

        collectResources(filesByBasedir, dirsByBasedir, baseDirs,
                         nonFileResources);
        iterateOverBaseDirs(baseDirs, dirsByBasedir, filesByBasedir);

        performFileOperations();
        performResourceOperations(nonFileResources);
    } finally {
        restoreExecutionState(savedFile, savedDestFile, savedDestDir, savedRc);
    }
}

private ResourceCollection getResourceCollectionToRestore() {
    if (file == null && destFile != null && rcs.size() == 1) {
        return (ResourceCollection) rcs.elementAt(0);
    }
    return null;
}

private boolean validateForExecution() {
    try {
        validateAttributes();
        return true;
    } catch (BuildException e) {
        if (failonerror
            || !MSG_WHEN_COPYING_EMPTY_RC_TO_FILE.equals(getMessage(e))) {
            throw e;
        }
        log("Warning: " + getMessage(e), Project.MSG_ERR);
        return false;
    }
}

private void collectResources(HashMap filesByBasedir,
                              HashMap dirsByBasedir,
                              HashSet baseDirs,
                              ArrayList nonFileResources) {
    int size = rcs.size();
    for (int i = 0; i < size; i++) {
        ResourceCollection rc =
            (ResourceCollection) rcs.elementAt(i);

        if (rc instanceof FileSet && rc.isFilesystemOnly()) {
            collectFileSet((FileSet) rc, filesByBasedir,
                           dirsByBasedir, baseDirs);
        } else {
            collectResourceCollection(rc, filesByBasedir,
                                      dirsByBasedir, baseDirs,
                                      nonFileResources);
        }
    }
}

private void collectFileSet(FileSet fs,
                            HashMap filesByBasedir,
                            HashMap dirsByBasedir,
                            HashSet baseDirs) {
    DirectoryScanner scanner = getDirectoryScanner(fs);
    if (scanner == null) {
        return;
    }

    File fromDir = fs.getDir(getProject());
    String[] sourceFiles = scanner.getIncludedFiles();
    String[] sourceDirs = scanner.getIncludedDirectories();

    if (isCompleteDirectory(fs, scanner)) {
        completeDirMap.put(fromDir, destDir);
    }

    add(fromDir, sourceFiles, filesByBasedir);
    add(fromDir, sourceDirs, dirsByBasedir);
    baseDirs.add(fromDir);
}

private DirectoryScanner getDirectoryScanner(FileSet fs) {
    try {
        return fs.getDirectoryScanner(getProject());
    } catch (BuildException e) {
        String message = getMessage(e);
        if (failonerror
            || message == null
            || !message.endsWith(DirectoryScanner.DOES_NOT_EXIST_POSTFIX)) {
            throw e;
        }

        logWarningUnlessQuiet(message);
        return null;
    }
}

private boolean isCompleteDirectory(FileSet fs,
                                    DirectoryScanner scanner) {
    return !flatten
        && mapperElement == null
        && scanner.isEverythingIncluded()
        && !fs.hasPatterns();
}

private void collectResourceCollection(ResourceCollection rc,
                                       HashMap filesByBasedir,
                                       HashMap dirsByBasedir,
                                       HashSet baseDirs,
                                       ArrayList nonFileResources) {
    ensureSupportedResourceCollection(rc);

    Iterator resources = rc.iterator();
    while (resources.hasNext()) {
        Resource resource = (Resource) resources.next();
        collectResource(resource, filesByBasedir, dirsByBasedir,
                        baseDirs, nonFileResources);
    }
}

private void ensureSupportedResourceCollection(ResourceCollection rc) {
    if (!rc.isFilesystemOnly() && !supportsNonFileResources()) {
        throw new BuildException(
            "Only FileSystem resources are supported.");
    }
}

private void collectResource(Resource resource,
                             HashMap filesByBasedir,
                             HashMap dirsByBasedir,
                             HashSet baseDirs,
                             ArrayList nonFileResources) {
    if (!resource.isExists()) {
        handleMissingResource(resource);
        return;
    }

    FileProvider provider =
        (FileProvider) resource.as(FileProvider.class);

    if (!resource.isDirectory() && provider == null) {
        nonFileResources.add(resource);
        return;
    }

    File baseDir = NULL_FILE_PLACEHOLDER;
    String name = resource.getName();

    if (provider != null) {
        FileResource fileResource =
            ResourceUtils.asFileResource(provider);
        baseDir = getKeyFile(fileResource.getBaseDir());

        if (fileResource.getBaseDir() == null) {
            name = fileResource.getFile().getAbsolutePath();
        }
    }

    Map destination = resource.isDirectory()
        ? (Map) dirsByBasedir
        : (Map) filesByBasedir;

    add(baseDir, name, destination);
    baseDirs.add(baseDir);
}

private void handleMissingResource(Resource resource) {
    String message = "Warning: Could not find resource "
        + resource.toLongString() + " to copy.";

    if (failonerror) {
        throw new BuildException(message);
    }

    if (!quiet) {
        log(message, Project.MSG_ERR);
    }
}

private void performFileOperations() {
    try {
        doFileOperations();
    } catch (BuildException e) {
        handleOperationFailure(e);
    }
}

private void performResourceOperations(ArrayList nonFileResources) {
    if (nonFileResources.isEmpty() && singleResource == null) {
        return;
    }

    Resource[] resources = (Resource[]) nonFileResources.toArray(
        new Resource[nonFileResources.size()]);
    Map resourceMap = scan(resources, destDir);

    if (singleResource != null) {
        resourceMap.put(singleResource,
                        new String[] {destFile.getAbsolutePath()});
    }

    try {
        doResourceOperations(resourceMap);
    } catch (BuildException e) {
        handleOperationFailure(e);
    }
}

private void handleOperationFailure(BuildException e) {
    if (failonerror) {
        throw e;
    }
    logWarningUnlessQuiet(getMessage(e));
}

private void logWarningUnlessQuiet(String message) {
    if (!quiet) {
        log("Warning: " + message, Project.MSG_ERR);
    }
}

private void restoreExecutionState(File savedFile,
                                   File savedDestFile,
                                   File savedDestDir,
                                   ResourceCollection savedRc) {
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