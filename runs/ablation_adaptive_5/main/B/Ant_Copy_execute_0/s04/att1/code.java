public void execute() throws BuildException {
    File savedFile = file;
    File savedDestFile = destFile;
    File savedDestDir = destDir;
    ResourceCollection savedRc = getSavedResourceCollection();

    try {
        if (!validateForExecution()) {
            return;
        }

        copySingleFile();

        ArrayList nonFileResources = collectResourceCollections();
        performFileOperations();
        performResourceOperations(nonFileResources);
    } finally {
        restoreState(savedFile, savedDestFile, savedDestDir, savedRc);
    }
}

private ResourceCollection getSavedResourceCollection() {
    if (file == null && destFile != null && rcs.size() == 1) {
        return (ResourceCollection) rcs.elementAt(0);
    }
    return null;
}

private boolean validateForExecution() throws BuildException {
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

private ArrayList collectResourceCollections() throws BuildException {
    HashMap filesByBasedir = new HashMap();
    HashMap dirsByBasedir = new HashMap();
    HashSet baseDirs = new HashSet();
    ArrayList nonFileResources = new ArrayList();

    int size = rcs.size();
    for (int i = 0; i < size; i++) {
        ResourceCollection rc = (ResourceCollection) rcs.elementAt(i);
        collectResourceCollection(rc, filesByBasedir, dirsByBasedir,
                                  baseDirs, nonFileResources);
    }

    iterateOverBaseDirs(baseDirs, dirsByBasedir, filesByBasedir);
    return nonFileResources;
}

private void collectResourceCollection(ResourceCollection rc,
                                       HashMap filesByBasedir,
                                       HashMap dirsByBasedir,
                                       HashSet baseDirs,
                                       ArrayList nonFileResources)
    throws BuildException {

    if (rc instanceof FileSet && rc.isFilesystemOnly()) {
        collectFileSet((FileSet) rc, filesByBasedir,
                       dirsByBasedir, baseDirs);
    } else {
        collectResources(rc, filesByBasedir, dirsByBasedir,
                         baseDirs, nonFileResources);
    }
}

private void collectFileSet(FileSet fileSet,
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

private void collectResources(ResourceCollection rc,
                              HashMap filesByBasedir,
                              HashMap dirsByBasedir,
                              HashSet baseDirs,
                              ArrayList nonFileResources)
    throws BuildException {

    ensureSupportedResourceCollection(rc);

    Iterator resources = rc.iterator();
    while (resources.hasNext()) {
        Resource resource = (Resource) resources.next();
        collectResource(resource, filesByBasedir, dirsByBasedir,
                        baseDirs, nonFileResources);
    }
}

private void ensureSupportedResourceCollection(ResourceCollection rc)
    throws BuildException {

    if (!rc.isFilesystemOnly() && !supportsNonFileResources()) {
        throw new BuildException(
            "Only FileSystem resources are supported.");
    }
}

private void collectResource(Resource resource,
                             HashMap filesByBasedir,
                             HashMap dirsByBasedir,
                             HashSet baseDirs,
                             ArrayList nonFileResources)
    throws BuildException {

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

    Map resourcesByBasedir = resource.isDirectory()
        ? dirsByBasedir : filesByBasedir;

    add(baseDir, name, resourcesByBasedir);
    baseDirs.add(baseDir);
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

private void handleOperationFailure(BuildException e)
    throws BuildException {

    if (failonerror) {
        throw e;
    }

    logWarning(getMessage(e));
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