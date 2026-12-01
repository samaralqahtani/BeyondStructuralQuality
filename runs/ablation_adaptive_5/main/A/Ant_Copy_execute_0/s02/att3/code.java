public void execute() throws BuildException {
    File savedFile = file;
    File savedDestFile = destFile;
    File savedDestDir = destDir;
    ResourceCollection savedRc = getResourceCollectionRemovedByValidation();

    try {
        if (!validateExecutionAttributes()) {
            return;
        }

        copySingleFile();

        ResourceGroups groups = collectResources();
        iterateOverBaseDirs(
            groups.baseDirs,
            groups.dirsByBasedir,
            groups.filesByBasedir
        );

        performFileOperations();
        performResourceOperations(groups.nonFileResources);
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

private boolean validateExecutionAttributes() {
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

private ResourceGroups collectResources() {
    ResourceGroups groups = new ResourceGroups();

    for (int i = 0; i < rcs.size(); i++) {
        ResourceCollection rc = (ResourceCollection) rcs.elementAt(i);

        if (isFilesystemFileSet(rc)) {
            collectFileSet((FileSet) rc, groups);
        } else {
            collectResourceCollection(rc, groups);
        }
    }

    return groups;
}

private boolean isFilesystemFileSet(ResourceCollection rc) {
    return rc instanceof FileSet && rc.isFilesystemOnly();
}

private void collectFileSet(FileSet fileSet, ResourceGroups groups) {
    DirectoryScanner scanner = getDirectoryScanner(fileSet);
    if (scanner == null) {
        return;
    }

    File fromDir = fileSet.getDir(getProject());
    String[] sourceFiles = scanner.getIncludedFiles();
    String[] sourceDirectories = scanner.getIncludedDirectories();

    if (isCompleteDirectory(fileSet, scanner)) {
        completeDirMap.put(fromDir, destDir);
    }

    add(fromDir, sourceFiles, groups.filesByBasedir);
    add(fromDir, sourceDirectories, groups.dirsByBasedir);
    groups.baseDirs.add(fromDir);
}

private DirectoryScanner getDirectoryScanner(FileSet fileSet) {
    try {
        return fileSet.getDirectoryScanner(getProject());
    } catch (BuildException e) {
        if (failonerror
            || !getMessage(e).endsWith(
                DirectoryScanner.DOES_NOT_EXIST_POSTFIX)) {
            throw e;
        }

        logWarning(e);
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
    ResourceGroups groups
) {
    validateResourceCollectionSupport(collection);

    Iterator resources = collection.iterator();
    while (resources.hasNext()) {
        collectResource((Resource) resources.next(), groups);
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

private void collectResource(Resource resource, ResourceGroups groups) {
    if (!resource.isExists()) {
        handleMissingResource(resource);
        return;
    }

    File baseDir = NULL_FILE_PLACEHOLDER;
    String name = resource.getName();
    FileProvider fileProvider =
        (FileProvider) resource.as(FileProvider.class);

    if (fileProvider != null) {
        FileResource fileResource =
            ResourceUtils.asFileResource(fileProvider);
        baseDir = getKeyFile(fileResource.getBaseDir());

        if (fileResource.getBaseDir() == null) {
            name = fileResource.getFile().getAbsolutePath();
        }
    }

    if (resource.isDirectory() || fileProvider != null) {
        collectFilesystemResource(
            resource,
            baseDir,
            name,
            fileProvider,
            groups
        );
    } else {
        groups.nonFileResources.add(resource);
    }
}

private void collectFilesystemResource(
    Resource resource,
    File baseDir,
    String name,
    FileProvider fileProvider,
    ResourceGroups groups
) {
    HashMap resourcesByBasedir = resource.isDirectory()
        ? groups.dirsByBasedir
        : groups.filesByBasedir;

    add(baseDir, name, resourcesByBasedir);
    groups.baseDirs.add(baseDir);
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
        new Resource[nonFileResources.size()]
    );
    Map resourceMap = scan(resources, destDir);

    if (singleResource != null) {
        resourceMap.put(
            singleResource,
            new String[] {destFile.getAbsolutePath()}
        );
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
    logWarning(e);
}

private void logWarning(BuildException e) {
    if (!quiet) {
        log("Warning: " + getMessage(e), Project.MSG_ERR);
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

private static final class ResourceGroups {
    private final HashMap filesByBasedir = new HashMap();
    private final HashMap dirsByBasedir = new HashMap();
    private final HashSet baseDirs = new HashSet();
    private final ArrayList nonFileResources = new ArrayList();
}