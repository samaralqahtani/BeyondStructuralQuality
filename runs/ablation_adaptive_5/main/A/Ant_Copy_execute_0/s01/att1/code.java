public void execute() throws BuildException {
    File savedFile = file;
    File savedDestFile = destFile;
    File savedDestDir = destDir;
    ResourceCollection savedRc = getResourceCollectionRemovedByValidation();

    try {
        if (!validateAttributesForExecution()) {
            return;
        }

        copySingleFile();

        Map filesByBasedir = new HashMap();
        Map dirsByBasedir = new HashMap();
        Set baseDirs = new HashSet();
        List nonFileResources = new ArrayList();

        collectResources(
            filesByBasedir,
            dirsByBasedir,
            baseDirs,
            nonFileResources
        );

        iterateOverBaseDirs(baseDirs, dirsByBasedir, filesByBasedir);
        executeFileOperations();
        executeResourceOperations(nonFileResources);
    } finally {
        restoreState(savedFile, savedDestFile, savedDestDir, savedRc);
    }
}

private ResourceCollection getResourceCollectionRemovedByValidation() {
    if (file == null && destFile != null && rcs.size() == 1) {
        return (ResourceCollection) rcs.elementAt(0);
    }
    return null;
}

private boolean validateAttributesForExecution() {
    try {
        validateAttributes();
        return true;
    } catch (BuildException e) {
        String message = getMessage(e);
        if (failonerror
                || !MSG_WHEN_COPYING_EMPTY_RC_TO_FILE.equals(message)) {
            throw e;
        }

        log("Warning: " + message, Project.MSG_ERR);
        return false;
    }
}

private void collectResources(
        Map filesByBasedir,
        Map dirsByBasedir,
        Set baseDirs,
        List nonFileResources) {

    for (int i = 0; i < rcs.size(); i++) {
        ResourceCollection rc =
            (ResourceCollection) rcs.elementAt(i);

        if (isFilesystemFileSet(rc)) {
            collectFileSet(
                (FileSet) rc,
                filesByBasedir,
                dirsByBasedir,
                baseDirs
            );
        } else {
            collectResourceCollection(
                rc,
                filesByBasedir,
                dirsByBasedir,
                baseDirs,
                nonFileResources
            );
        }
    }
}

private boolean isFilesystemFileSet(ResourceCollection rc) {
    return rc instanceof FileSet && rc.isFilesystemOnly();
}

private void collectFileSet(
        FileSet fileSet,
        Map filesByBasedir,
        Map dirsByBasedir,
        Set baseDirs) {

    DirectoryScanner scanner = getDirectoryScanner(fileSet);
    if (scanner == null) {
        return;
    }

    File fromDir = fileSet.getDir(getProject());

    if (isCompleteDirectory(fileSet, scanner)) {
        completeDirMap.put(fromDir, destDir);
    }

    add(fromDir, scanner.getIncludedFiles(), filesByBasedir);
    add(fromDir, scanner.getIncludedDirectories(), dirsByBasedir);
    baseDirs.add(fromDir);
}

private DirectoryScanner getDirectoryScanner(FileSet fileSet) {
    try {
        return fileSet.getDirectoryScanner(getProject());
    } catch (BuildException e) {
        String message = getMessage(e);
        boolean missingBaseDirectory =
            message != null
                && message.endsWith(
                    DirectoryScanner.DOES_NOT_EXIST_POSTFIX
                );

        if (failonerror || !missingBaseDirectory) {
            throw e;
        }

        logWarning(message);
        return null;
    }
}

private boolean isCompleteDirectory(
        FileSet fileSet,
        DirectoryScanner scanner) {

    return !flatten
        && mapperElement == null
        && scanner.isEverythingIncluded()
        && !fileSet.hasPatterns();
}

private void collectResourceCollection(
        ResourceCollection resourceCollection,
        Map filesByBasedir,
        Map dirsByBasedir,
        Set baseDirs,
        List nonFileResources) {

    validateResourceCollection(resourceCollection);

    Iterator resources = resourceCollection.iterator();
    while (resources.hasNext()) {
        Resource resource = (Resource) resources.next();

        if (!resource.isExists()) {
            handleMissingResource(resource);
            continue;
        }

        collectResource(
            resource,
            filesByBasedir,
            dirsByBasedir,
            baseDirs,
            nonFileResources
        );
    }
}

private void validateResourceCollection(
        ResourceCollection resourceCollection) {

    if (!resourceCollection.isFilesystemOnly()
            && !supportsNonFileResources()) {
        throw new BuildException(
            "Only FileSystem resources are supported."
        );
    }
}

private void handleMissingResource(Resource resource) {
    String message =
        "Warning: Could not find resource "
            + resource.toLongString()
            + " to copy.";

    if (failonerror) {
        throw new BuildException(message);
    }

    if (!quiet) {
        log(message, Project.MSG_ERR);
    }
}

private void collectResource(
        Resource resource,
        Map filesByBasedir,
        Map dirsByBasedir,
        Set baseDirs,
        List nonFileResources) {

    FileProvider fileProvider =
        (FileProvider) resource.as(FileProvider.class);

    if (!resource.isDirectory() && fileProvider == null) {
        nonFileResources.add(resource);
        return;
    }

    File baseDir = NULL_FILE_PLACEHOLDER;
    String name = resource.getName();

    if (fileProvider != null) {
        FileResource fileResource =
            ResourceUtils.asFileResource(fileProvider);

        baseDir = getKeyFile(fileResource.getBaseDir());
        if (fileResource.getBaseDir() == null) {
            name = fileResource.getFile().getAbsolutePath();
        }
    }

    Map resourcesByBasedir =
        resource.isDirectory() ? dirsByBasedir : filesByBasedir;

    add(baseDir, name, resourcesByBasedir);
    baseDirs.add(baseDir);
}

private void executeFileOperations() {
    try {
        doFileOperations();
    } catch (BuildException e) {
        handleOperationFailure(e);
    }
}

private void executeResourceOperations(List nonFileResources) {
    if (nonFileResources.isEmpty() && singleResource == null) {
        return;
    }

    Resource[] resources = (Resource[]) nonFileResources.toArray(
        new Resource[nonFileResources.size()]
    );

    Map resourceCopyMap = scan(resources, destDir);

    if (singleResource != null) {
        resourceCopyMap.put(
            singleResource,
            new String[] {destFile.getAbsolutePath()}
        );
    }

    try {
        doResourceOperations(resourceCopyMap);
    } catch (BuildException e) {
        handleOperationFailure(e);
    }
}

private void handleOperationFailure(BuildException exception) {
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

private void restoreState(
        File savedFile,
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