public void execute() throws BuildException {
    File savedFile = file; // may be altered in validateAttributes
    File savedDestFile = destFile;
    File savedDestDir = destDir;
    ResourceCollection savedRc = getResourceToSave();
    
    try {
        validateAndCopySingleFile();
        processResourceCollections();
    } finally {
        cleanup(savedFile, savedDestFile, savedDestDir, savedRc);
    }
}

private ResourceCollection getResourceToSave() {
    if (file == null && destFile != null && rcs.size() == 1) {
        return (ResourceCollection) rcs.elementAt(0);
    }
    return null;
}

private void validateAndCopySingleFile() throws BuildException {
    try {
        validateAttributes();
    } catch (BuildException e) {
        if (shouldFailOnError(e)) {
            throw e;
        } else {
            log("Warning: " + getMessage(e), Project.MSG_ERR);
            return;
        }
    }
    copySingleFile();
}

private boolean shouldFailOnError(BuildException e) {
    return failonerror || !getMessage(e).equals(MSG_WHEN_COPYING_EMPTY_RC_TO_FILE);
}

private void processResourceCollections() throws BuildException {
    ResourceProcessingContext context = new ResourceProcessingContext();
    collectResources(context);
    iterateOverBaseDirs(context.baseDirs, context.dirsByBasedir, context.filesByBasedir);
    
    doFileOperationsSafely();
    
    if (context.nonFileResources.size() > 0 || singleResource != null) {
        processNonFileResources(context);
    }
}

private void collectResources(ResourceProcessingContext context) throws BuildException {
    final int size = rcs.size();
    for (int i = 0; i < size; i++) {
        ResourceCollection rc = (ResourceCollection) rcs.elementAt(i);
        if (isFileSetToProcess(rc)) {
            processFileSet((FileSet) rc, context);
        } else {
            processNonFileSetResources(rc, context);
        }
    }
}

private boolean isFileSetToProcess(ResourceCollection rc) {
    return rc instanceof FileSet && rc.isFilesystemOnly();
}

private void processFileSet(FileSet fs, ResourceProcessingContext context) throws BuildException {
    DirectoryScanner ds = null;
    try {
        ds = getFileSetDirectoryScanner(fs);
    } catch (BuildException e) {
        handleFileSetError(e);
        return;
    }
    
    File fromDir = fs.getDir(getProject());
    String[] srcFiles = ds.getIncludedFiles();
    String[] srcDirs = ds.getIncludedDirectories();
    
    if (shouldMapCompleteDirectory(ds, fs)) {
        completeDirMap.put(fromDir, destDir);
    }
    
    add(fromDir, srcFiles, context.filesByBasedir);
    add(fromDir, srcDirs, context.dirsByBasedir);
    context.baseDirs.add(fromDir);
}

private DirectoryScanner getFileSetDirectoryScanner(FileSet fs) throws BuildException {
    try {
        return fs.getDirectoryScanner(getProject());
    } catch (BuildException e) {
        if (failonerror || !getMessage(e).endsWith(DirectoryScanner.DOES_NOT_EXIST_POSTFIX)) {
            throw e;
        } else {
            if (!quiet) {
                log("Warning: " + getMessage(e), Project.MSG_ERR);
            }
            throw e;
        }
    }
}

private void handleFileSetError(BuildException e) throws BuildException {
    if (failonerror || !getMessage(e).endsWith(DirectoryScanner.DOES_NOT_EXIST_POSTFIX)) {
        throw e;
    } else {
        if (!quiet) {
            log("Warning: " + getMessage(e), Project.MSG_ERR);
        }
    }
}

private boolean shouldMapCompleteDirectory(DirectoryScanner ds, FileSet fs) {
    return !flatten && mapperElement == null 
        && ds.isEverythingIncluded() && !fs.hasPatterns();
}

private void processNonFileSetResources(ResourceCollection rc, ResourceProcessingContext context) 
        throws BuildException {
    if (!rc.isFilesystemOnly() && !supportsNonFileResources()) {
        throw new BuildException("Only FileSystem resources are supported.");
    }
    
    Iterator resources = rc.iterator();
    while (resources.hasNext()) {
        processResource((Resource) resources.next(), context);
    }
}

private void processResource(Resource r, ResourceProcessingContext context) throws BuildException {
    if (!r.isExists()) {
        handleMissingResource(r);
        return;
    }
    
    FileResourceInfo info = getFileResourceInfo(r);
    
    if (r.isDirectory() || info.fileProvider != null) {
        add(info.baseDir, info.name, 
            r.isDirectory() ? context.dirsByBasedir : context.filesByBasedir);
        context.baseDirs.add(info.baseDir);
    } else {
        context.nonFileResources.add(r);
    }
}

private void handleMissingResource(Resource r) throws BuildException {
    String message = "Warning: Could not find resource " 
        + r.toLongString() + " to copy.";
    if (!failonerror) {
        if (!quiet) {
            log(message, Project.MSG_ERR);
        }
    } else {
        throw new BuildException(message);
    }
}

private FileResourceInfo getFileResourceInfo(Resource r) {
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
    
    return new FileResourceInfo(baseDir, name, fp);
}

private static class FileResourceInfo {
    final File baseDir;
    final String name;
    final FileProvider fileProvider;
    
    FileResourceInfo(File baseDir, String name, FileProvider fileProvider) {
        this.baseDir = baseDir;
        this.name = name;
        this.fileProvider = fileProvider;
    }
}

private void doFileOperationsSafely() throws BuildException {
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

private void processNonFileResources(ResourceProcessingContext context) throws BuildException {
    Resource[] nonFiles = (Resource[]) context.nonFileResources.toArray(
        new Resource[context.nonFileResources.size()]);
    Map map = scan(nonFiles, destDir);
    
    if (singleResource != null) {
        map.put(singleResource, new String[] { destFile.getAbsolutePath() });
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

private void cleanup(File savedFile, File savedDestFile, File savedDestDir, 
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

private static class ResourceProcessingContext {
    final HashMap filesByBasedir = new HashMap();
    final HashMap dirsByBasedir = new HashMap();
    final HashSet baseDirs = new HashSet();
    final ArrayList nonFileResources = new ArrayList();
}