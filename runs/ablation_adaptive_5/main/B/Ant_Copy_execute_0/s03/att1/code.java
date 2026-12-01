public void execute() throws BuildException {
    File savedFile = file;
    File savedDestFile = destFile;
    File savedDestDir = destDir;
    ResourceCollection savedRc = getResourceCollectionToRestore();

    try {
        if (!validateCopyAttributes()) {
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
        restoreState(savedFile, savedDestFile, savedDestDir, savedRc);
    }
}

private ResourceCollection getResourceCollectionToRestore() {
    if (file == null && destFile != null && rcs.size() == 1) {
        return (ResourceCollection) rcs.elementAt(0);
    }
    return null;
}

private boolean validateCopyAttributes() throws BuildException {
    try {
        validateAttributes();
        return true;
    } catch (BuildException e) {
        if (failonerror
            || !getMessage(e).equals(MSG_WHEN_COPYING_EMPTY_RC_TO_FILE)) {
            throw e;
        }
        log("Warning: " + getMessage(e), Project.MSG_ERR);
        return false;
    }
}

private void collectResources(HashMap filesByBasedir,
                              HashMap dirsByBasedir,
                              HashSet baseDirs,
                              ArrayList nonFileResources)
    throws BuildException {
    int size = rcs.size();
    for (int i = 0; i < size; i++) {
        ResourceCollection rc =
            (ResourceCollection) rcs.elementAt(i);

        if (rc instanceof FileSet && rc.isFilesystemOnly()) {
            collectFileSetResources((FileSet) rc, filesByBasedir,
                                    dirsByBasedir, baseDirs);
        } else {
            collectGeneralResources(rc, filesByBasedir, dirsByBasedir,
                                    baseDirs, nonFileResources);
        }
    }
}

private void collectFileSetResources(FileSet fileSet,
                                     HashMap filesByBasedir,
                                     HashMap dirsByBasedir,
                                     HashSet baseDirs)
    throws BuildException {
    DirectoryScanner scanner = getDirectoryScanner(fileSet);
    if (scanner == null) {
        return;
    }

    File fromDir = fileSet.getDir(getProject());
    String[] sourceFiles = scanner.getIncludedFiles();
    String[] sourceDirs = scanner.getIncludedDirectories();

    if (isCompleteDirectory(fileSet, scanner)) {
        completeDirMap.put(fromDir, destDir);
    }

    add(fromDir, sourceFiles, filesByBasedir);
    add(fromDir, sourceDirs, dirsByBasedir);
    baseDirs.add(fromDir);
}

private DirectoryScanner getDirectoryScanner(FileSet fileSet)
    throws BuildException {
    try {
        return fileSet.getDirectoryScanner(getProject());
    } catch (BuildException e) {
        String message = getMessage(e);
        if (failonerror
            || !message.endsWith(DirectoryScanner.DOES_NOT_EXIST_POSTFIX)) {
            throw e;
        }
        logWarning(message);
        return null;
    }
}

private boolean isCompleteDirectory(FileSet fileSet,
                                    DirectoryScanner scanner) {
    return !flatten
        && mapperElement == null
        && scanner.isEverythingIncluded()
        && !fileSet.hasPatterns();
}

private void collectGeneralResources(ResourceCollection collection,
                                     HashMap filesByBasedir,
                                     HashMap dirsByBasedir,
                                     HashSet baseDirs,
                                     ArrayList nonFileResources)
    throws BuildException {
    validateResourceCollection(collection);

    Iterator resources = collection.iterator();
    while (resources.hasNext()) {
        Resource resource = (Resource) resources.next();
        if (!resource.isExists()) {
            handleMissingResource(resource);
        } else {
            collectResource(resource, filesByBasedir, dirsByBasedir,
                            baseDirs, nonFileResources);
        }
    }
}

private void validateResourceCollection(ResourceCollection collection)
    throws BuildException {
    if (!collection.isFilesystemOnly() && !supportsNonFileResources()) {
        throw new BuildException(
            "Only FileSystem resources are supported.");
    }
}

private void handleMissingResource(Resource resource)
    throws BuildException {
    String message = "Warning: Could not find resource "
        + resource.toLongString() + " to copy.";

    if (failonerror) {
        throw new BuildException(message);
    }
    if (!quiet) {
        log(message, Project.MSG_ERR);
    }
}

private void collectResource(Resource resource,
                             HashMap filesByBasedir,
                             HashMap dirsByBasedir,
                             HashSet baseDirs,
                             ArrayList nonFileResources) {
    File baseDir = NULL_FILE_PLACEHOLDER;
    String name = resource.getName();
    FileProvider provider =
        (FileProvider) resource.as(FileProvider.class);

    if (provider != null) {
        FileResource fileResource =
            ResourceUtils.asFileResource(provider);
        baseDir = getKeyFile(fileResource.getBaseDir());
        if (fileResource.getBaseDir() == null) {
            name = fileResource.getFile().getAbsolutePath();
        }
    }

    if (resource.isDirectory() || provider != null) {
        Map resourcesByBasedir = resource.isDirectory()
            ? dirsByBasedir : filesByBasedir;
        add(baseDir, name, resourcesByBasedir);
        baseDirs.add(baseDir);
    } else {
        nonFileResources.add(resource);
    }
}

private void performFileOperations() throws BuildException {
    try {
        doFileOperations();
    } catch (BuildException e) {
        handleOperationFailure(e);
    }
}

private void performResourceOperations(ArrayList nonFileResources)
    throws BuildException {
    if (nonFileResources.size() == 0 && singleResource == null) {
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

private void handleOperationFailure(BuildException exception)
    throws BuildException {
    if (failonerror) {
        throw exception;
    }
    logWarning(getMessage(exception));
}

private void logWarning(String message) {
    if (!quiet) {
        log("Warning: " + message, Project.MSG_ERR);
    }
}

private void restoreState(File savedFile,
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