public void execute() throws BuildException {
    File savedFile = file;
    File savedDestFile = destFile;
    File savedDestDir = destDir;
    ResourceCollection savedRc = getResourceCollectionRemovedByValidation();

    try {
        if (!validateForExecution()) {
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

private ResourceGroups collectResources() {
    ResourceGroups groups = new ResourceGroups();

    for (int i = 0; i < rcs.size(); i++) {
        ResourceCollection rc = (ResourceCollection) rcs.elementAt(i);

        if (rc instanceof FileSet && rc.isFilesystemOnly()) {
            collectFileSet((FileSet) rc, groups);
        } else {
            collectResourceCollection(rc, groups);
        }
    }

    return groups;
}

private void collectFileSet(FileSet fileSet, ResourceGroups groups) {
    DirectoryScanner scanner = getDirectoryScanner(fileSet);
    if (scanner == null) {
        return;
    }

    File fromDir = fileSet.getDir(getProject());

    if (!flatten
        && mapperElement == null
        && scanner.isEverythingIncluded()
        && !fileSet.hasPatterns()) {
        completeDirMap.put(fromDir, destDir);
    }

    add(fromDir, scanner.getIncludedFiles(), groups.filesByBasedir);
    add(fromDir, scanner.getIncludedDirectories(), groups.dirsByBasedir);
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

        warnUnlessQuiet(getMessage(e));
        return null;
    }
}

private void collectResourceCollection(
    ResourceCollection resourceCollection,
    ResourceGroups groups) {

    validateResourceCollection(resourceCollection);

    Iterator resources = resourceCollection.iterator();
    while (resources.hasNext()) {
        Resource resource = (Resource) resources.next();

        if (!resource.isExists()) {
            handleMissingResource(resource);
            continue;
        }

        collectResource(resource, groups);
    }
}

private void validateResourceCollection(
    ResourceCollection resourceCollection) {

    if (!resourceCollection.isFilesystemOnly()
        && !supportsNonFileResources()) {
        throw new BuildException(
            "Only FileSystem resources are supported.");
    }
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

private void collectResource(Resource resource, ResourceGroups groups) {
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

    if (resource.isDirectory()) {
        add(baseDir, name, groups.dirsByBasedir);
        groups.baseDirs.add(baseDir);
    } else if (fileProvider != null) {
        add(baseDir, name, groups.filesByBasedir);
        groups.baseDirs.add(baseDir);
    } else {
        groups.nonFileResources.add(resource);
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

private void handleOperationFailure(BuildException exception) {
    if (failonerror) {
        throw exception;
    }

    warnUnlessQuiet(getMessage(exception));
}

private void warnUnlessQuiet(String message) {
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

private static final class ResourceGroups {
    private final HashMap filesByBasedir = new HashMap();
    private final HashMap dirsByBasedir = new HashMap();
    private final HashSet baseDirs = new HashSet();
    private final ArrayList nonFileResources = new ArrayList();
}