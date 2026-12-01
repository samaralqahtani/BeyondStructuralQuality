public void executeMain() throws BuildException {
    checkAttributesAndElements();
    
    File renamedFile = null;
    addingNewFiles = true;
    
    prepareExecution();
    
    ResourceCollection[] resourceCollections = collectResourceCollections();
    ArchiveState state = getResourcesToAdd(resourceCollections, zipFile, false);
    
    // Quick exit if the target is up to date
    if (!state.isOutOfDate()) {
        cleanUp();
        return;
    }
    
    validateAndPrepareZipFile();
    
    if (shouldCreateEmptyZip(state)) {
        createEmptyZip(zipFile);
        cleanUp();
        return;
    }
    
    executeZipOperation(resourceCollections, state, renamedFile);
}

private void prepareExecution() {
    processDoUpdate();
    processGroupFilesets();
}

private ResourceCollection[] collectResourceCollections() {
    Vector<ResourceCollection> vfss = new Vector<>();
    
    if (baseDir != null) {
        FileSet fs = (FileSet) getImplicitFileSet().clone();
        fs.setDir(baseDir);
        vfss.addElement(fs);
    }
    
    for (int i = 0; i < resources.size(); i++) {
        ResourceCollection rc = (ResourceCollection) resources.elementAt(i);
        vfss.addElement(rc);
    }
    
    ResourceCollection[] fss = new ResourceCollection[vfss.size()];
    vfss.copyInto(fss);
    return fss;
}

private void validateAndPrepareZipFile() {
    File parent = zipFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
        throw new BuildException("Failed to create missing parent directory for " + zipFile);
    }
    updatedFile = true;
}

private boolean shouldCreateEmptyZip(ArchiveState state) {
    return !zipFile.exists() && state.isWithoutAnyResources();
}

private void executeZipOperation(ResourceCollection[] resourceCollections, 
                                ArchiveState state, File renamedFile) {
    boolean success = false;
    ZipOutputStream zOut = null;
    
    try {
        renamedFile = setupForUpdate(renamedFile);
        zOut = createZipOutputStream();
        
        Resource[][] addThem = state.getResourcesToAdd();
        addResourcesToArchive(resourceCollections, addThem, zOut);
        
        if (doUpdate) {
            addExistingResources(renamedFile, zOut);
        }
        
        finalizeArchive(zOut);
        success = true;
        
    } catch (IOException ioe) {
        handleZipException(ioe, renamedFile);
    } finally {
        closeZout(zOut, success);
        cleanUp();
    }
}

private File setupForUpdate(File renamedFile) throws IOException {
    if (doUpdate) {
        renamedFile = renameFile();
    }
    
    String action = doUpdate ? "Updating " : "Building ";
    if (!skipWriting) {
        log(action + archiveType + ": " + zipFile.getAbsolutePath());
    }
    
    return renamedFile;
}

private ZipOutputStream createZipOutputStream() throws IOException {
    if (skipWriting) {
        return null;
    }
    
    ZipOutputStream zOut = new ZipOutputStream(zipFile);
    zOut.setEncoding(encoding);
    zOut.setUseLanguageEncodingFlag(useLanguageEncodingFlag);
    zOut.setCreateUnicodeExtraFields(createUnicodeExtraFields.getPolicy());
    zOut.setFallbackToUTF8(fallBackToUTF8);
    zOut.setMethod(doCompress ? ZipOutputStream.DEFLATED : ZipOutputStream.STORED);
    zOut.setLevel(level);
    
    initZipOutputStream(zOut);
    return zOut;
}

private void addResourcesToArchive(ResourceCollection[] resourceCollections,
                                  Resource[][] addThem, 
                                  ZipOutputStream zOut) throws IOException {
    for (int i = 0; i < resourceCollections.length; i++) {
        if (addThem[i].length != 0) {
            addResources(resourceCollections[i], addThem[i], zOut);
        }
    }
}

private void addExistingResources(File renamedFile, ZipOutputStream zOut) throws IOException {
    addingNewFiles = false;
    ZipFileSet oldFiles = createOldFilesFileSet(renamedFile);
    
    Resource[] resourcesToAdd = getRemainingResources(oldFiles);
    addResources(oldFiles, resourcesToAdd, zOut);
    
    cleanupTemporaryFile(renamedFile);
}

private ZipFileSet createOldFilesFileSet(File renamedFile) {
    ZipFileSet oldFiles = new ZipFileSet();
    oldFiles.setProject(getProject());
    oldFiles.setSrc(renamedFile);
    oldFiles.setDefaultexcludes(false);
    
    for (int i = 0; i < addedFiles.size(); i++) {
        PatternSet.NameEntry ne = oldFiles.createExclude();
        ne.setName((String) addedFiles.elementAt(i));
    }
    
    return oldFiles;
}

private Resource[] getRemainingResources(ZipFileSet oldFiles) {
    DirectoryScanner ds = oldFiles.getDirectoryScanner(getProject());
    ((ZipScanner) ds).setEncoding(encoding);
    
    String[] files = ds.getIncludedFiles();
    Resource[] fileResources = new Resource[files.length];
    for (int i = 0; i < files.length; i++) {
        fileResources[i] = ds.getResource(files[i]);
    }
    
    if (doFilesonly) {
        return fileResources;
    }
    
    String[] directories = ds.getIncludedDirectories();
    Resource[] dirResources = new Resource[directories.length];
    for (int i = 0; i < directories.length; i++) {
        dirResources[i] = ds.getResource(directories[i]);
    }
    
    Resource[] allResources = new Resource[fileResources.length + dirResources.length];
    System.arraycopy(dirResources, 0, allResources, 0, dirResources.length);
    System.arraycopy(fileResources, 0, allResources, dirResources.length, fileResources.length);
    
    return allResources;
}

private void cleanupTemporaryFile(File renamedFile) {
    if (!renamedFile.delete()) {
        log("Warning: unable to delete temporary file " + renamedFile.getName(), Project.MSG_WARN);
    }
}

private void finalizeArchive(ZipOutputStream zOut) throws IOException {
    if (zOut != null) {
        zOut.setComment(comment);
    }
    finalizeZipOutputStream(zOut);
}

private void handleZipException(IOException ioe, File renamedFile) {
    String msg = "Problem creating " + archiveType + ": " + ioe.getMessage();
    
    // Delete a bogus ZIP file (but only if it's not the original one)
    if ((!doUpdate || renamedFile != null) && !zipFile.delete()) {
        msg += " (and the archive is probably corrupt but I could not delete it)";
    }
    
    if (doUpdate && renamedFile != null) {
        try {
            FILE_UTILS.rename(renamedFile, zipFile);
        } catch (IOException e) {
            msg += " (and I couldn't rename the temporary file " + renamedFile.getName() + " back)";
        }
    }
    
    throw new BuildException(msg, ioe, getLocation());
}