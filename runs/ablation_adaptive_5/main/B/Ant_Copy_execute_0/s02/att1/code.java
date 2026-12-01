public void execute() throws BuildException {
    CopyState savedState = new CopyState();

    try {
        if (!validateCopyAttributes()) {
            return;
        }

        copySingleFile();

        Map filesByBasedir = new HashMap();
        Map dirsByBasedir = new HashMap();
        HashSet baseDirs = new HashSet();
        List nonFileResources = new ArrayList();

        collectResources(filesByBasedir, dirsByBasedir,
                         baseDirs, nonFileResources);

        iterateOverBaseDirs(baseDirs, dirsByBasedir, filesByBasedir);
        performFileOperations();
        performResourceOperations(nonFileResources);
    } finally {
        savedState.restore();
    }
}

private boolean validateCopyAttributes() {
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

private void collectResources(Map filesByBasedir,
                              Map dirsByBasedir,
                              HashSet baseDirs,
                              List nonFileResources) {
    int size = rcs.size();
    for (int i = 0; i < size; i++) {
        ResourceCollection rc =
            (ResourceCollection) rcs.elementAt(i);

        if (isFilesystemFileSet(rc)) {
            collectFileSet((FileSet) rc, filesByBasedir,
                           dirsByBasedir, baseDirs);
        } else {
            collectResourceCollection(rc, filesByBasedir,
                                      dirsByBasedir, baseDirs,
                                      nonFileResources);
        }
    }
}

private boolean isFilesystemFileSet(ResourceCollection rc) {
    return rc instanceof FileSet && rc.isFilesystemOnly();
}

private void collectFileSet(FileSet fileSet,
                            Map filesByBasedir,
                            Map dirsByBasedir,
                            HashSet baseDirs) {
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
        if (failonerror
            || !message.endsWith(DirectoryScanner.DOES_NOT_EXIST_POSTFIX)) {
            throw e;
        }

        logWarningUnlessQuiet(message);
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

private void collectResourceCollection(ResourceCollection rc,
                                       Map filesByBasedir,
                                       Map dirsByBasedir,
                                       HashSet baseDirs,
                                       List nonFileResources) {
    ensureSupportedResourceCollection(rc);

    Iterator resources = rc.iterator();
    while (resources.hasNext()) {
        Resource resource = (Resource) resources.next();

        if (!resourceExists(resource)) {
            continue;
        }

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

private boolean resourceExists(Resource resource) {
    if (resource.isExists()) {
        return true;
    }

    String message = "Warning: Could not find resource "
        + resource.toLongString() + " to copy.";

    if (failonerror) {
        throw new BuildException(message);
    }

    if (!quiet) {
        log(message, Project.MSG_ERR);
    }
    return false;
}

private void collectResource(Resource resource,
                             Map filesByBasedir,
                             Map dirsByBasedir,
                             HashSet baseDirs,
                             List nonFileResources) {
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

    Map targetMap = resource.isDirectory()
        ? dirsByBasedir : filesByBasedir;

    add(baseDir, name, targetMap);
    baseDirs.add(baseDir);
}

private void performFileOperations() {
    try {
        doFileOperations();
    } catch (BuildException e) {
        handleOperationFailure(e);
    }
}

private void performResourceOperations(List nonFileResources) {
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

private class CopyState {
    private final File savedFile;
    private final File savedDestFile;
    private final File savedDestDir;
    private final ResourceCollection savedResourceCollection;

    private CopyState() {
        savedFile = file;
        savedDestFile = destFile;
        savedDestDir = destDir;
        savedResourceCollection =
            file == null && destFile != null && rcs.size() == 1
                ? (ResourceCollection) rcs.elementAt(0)
                : null;
    }

    private void restore() {
        singleResource = null;
        file = savedFile;
        destFile = savedDestFile;
        destDir = savedDestDir;

        if (savedResourceCollection != null) {
            rcs.insertElementAt(savedResourceCollection, 0);
        }

        fileCopyMap.clear();
        dirCopyMap.clear();
        completeDirMap.clear();
    }
}