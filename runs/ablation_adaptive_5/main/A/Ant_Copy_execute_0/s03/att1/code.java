public void execute() throws BuildException {
    File savedFile = file;
    File savedDestFile = destFile;
    File savedDestDir = destDir;
    ResourceCollection savedRc = getResourceCollectionRemovedByValidation();

    try {
        if (!validateCopyAttributes()) {
            return;
        }

        copySingleFile();

        CopyResources resources = collectResources();
        iterateOverBaseDirs(
            resources.baseDirs,
            resources.dirsByBasedir,
            resources.filesByBasedir
        );

        executeFileOperations();
        executeResourceOperations(resources.nonFileResources);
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

private boolean validateCopyAttributes() {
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

private CopyResources collectResources() {
    CopyResources result = new CopyResources();

    for (int i = 0; i < rcs.size(); i++) {
        ResourceCollection collection =
            (ResourceCollection) rcs.elementAt(i);

        if (isFilesystemFileSet(collection)) {
            collectFileSet((FileSet) collection, result);
        } else {
            collectResourceCollection(collection, result);
        }
    }

    return result;
}

private boolean isFilesystemFileSet(ResourceCollection collection) {
    return collection instanceof FileSet && collection.isFilesystemOnly();
}

private void collectFileSet(FileSet fileSet, CopyResources result) {
    DirectoryScanner scanner = getDirectoryScanner(fileSet);
    if (scanner == null) {
        return;
    }

    File sourceDir = fileSet.getDir(getProject());
    String[] sourceFiles = scanner.getIncludedFiles();
    String[] sourceDirs = scanner.getIncludedDirectories();

    if (isCompleteDirectory(fileSet, scanner)) {
        completeDirMap.put(sourceDir, destDir);
    }

    add(sourceDir, sourceFiles, result.filesByBasedir);
    add(sourceDir, sourceDirs, result.dirsByBasedir);
    result.baseDirs.add(sourceDir);
}

private DirectoryScanner getDirectoryScanner(FileSet fileSet) {
    try {
        return fileSet.getDirectoryScanner(getProject());
    } catch (BuildException e) {
        String message = getMessage(e);
        if (failonerror
            || message == null
            || !message.endsWith(DirectoryScanner.DOES_NOT_EXIST_POSTFIX)) {
            throw e;
        }

        logWarning(message);
        return null;
    }
}

private boolean isCompleteDirectory(
    FileSet fileSet,
    DirectoryScanner scanner
) {
    return !flatten
        && mapperElement == null
        && scanner.isEverythingIncluded()
        && !fileSet.hasPatterns();
}

private void collectResourceCollection(
    ResourceCollection collection,
    CopyResources result
) {
    validateResourceCollectionSupport(collection);

    Iterator resources = collection.iterator();
    while (resources.hasNext()) {
        collectResource((Resource) resources.next(), result);
    }
}

private void validateResourceCollectionSupport(
    ResourceCollection collection
) {
    if (!collection.isFilesystemOnly() && !supportsNonFileResources()) {
        throw new BuildException(
            "Only FileSystem resources are supported."
        );
    }
}

private void collectResource(Resource resource, CopyResources result) {
    if (!resource.isExists()) {
        handleMissingResource(resource);
        return;
    }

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
        HashMap resourcesByBasedir = resource.isDirectory()
            ? result.dirsByBasedir
            : result.filesByBasedir;

        add(baseDir, name, resourcesByBasedir);
        result.baseDirs.add(baseDir);
    } else {
        result.nonFileResources.add(resource);
    }
}

private void handleMissingResource(Resource resource) {
    String message = "Warning: Could not find resource "
        + resource.toLongString() + " to copy.";

    if (failonerror) {
        throw new BuildException(message);
    }

    logWarning(message);
}

private void executeFileOperations() {
    try {
        doFileOperations();
    } catch (BuildException e) {
        handleOperationFailure(e);
    }
}

private void executeResourceOperations(ArrayList nonFileResources) {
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
    ResourceCollection savedRc
) {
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

private static final class CopyResources {
    private final HashMap filesByBasedir = new HashMap();
    private final HashMap dirsByBasedir = new HashMap();
    private final HashSet baseDirs = new HashSet();
    private final ArrayList nonFileResources = new ArrayList();
}