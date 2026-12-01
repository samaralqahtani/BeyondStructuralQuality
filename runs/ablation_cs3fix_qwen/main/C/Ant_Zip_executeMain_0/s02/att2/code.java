public void executeMain() throws BuildException {
    checkAttributesAndElements();
    
    processDoUpdate();
    processGroupFilesets();
    
    ResourceCollection[] fss = prepareResourceCollections();
    ArchiveState state = getResourcesToAdd(fss, zipFile, false);
    
    if (!state.isOutOfDate()) {
        return;
    }
    
    handleParentDirectory();
    
    if (shouldCreateEmptyZip(state)) {
        return;
    }
    
    File renamedFile = handleUpdateMode();
    logArchiveAction(renamedFile);
    
    executeZipProcess(fss, state, renamedFile);
}

private ResourceCollection[] prepareResourceCollections() {
    Vector vfss = new Vector();
    
    if (baseDir != null) {
        FileSet fs = (FileSet) getImplicitFileSet().clone();
        fs.setDir(baseDir);
        vfss.addElement(fs);
    }
    
    final int size = resources.size();
    for (int i = 0; i < size; i++) {
        ResourceCollection rc = (ResourceCollection) resources.elementAt(i);
        vfss.addElement(rc);
    }
    
    ResourceCollection[] fss = new ResourceCollection[vfss.size()];
    vfss.copyInto(fss);
    return fss;
}

private void handleParentDirectory() throws BuildException {
    File parent = zipFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
        throw new BuildException("Failed to create missing parent directory for " + zipFile);
    }
    updatedFile = true;
}

private boolean shouldCreateEmptyZip(ArchiveState state) throws BuildException {
    if (!zipFile.exists() && state.isWithoutAnyResources()) {
        createEmptyZip(zipFile);
        return true;
    }
    return false;
}

private File handleUpdateMode() {
    if (doUpdate) {
        addingNewFiles = true;
        return renameFile();
    }
    return null;
}

private void logArchiveAction(File renamedFile) {
    if (!skipWriting) {
        String action = doUpdate ? "Updating " : "Building ";
        log(action + archiveType + ": " + zipFile.getAbsolutePath());
    }
}

private void executeZipProcess(ResourceCollection[] fss, ArchiveState state, File renamedFile) throws BuildException {
    ZipOutputStream zOut = null;
    boolean success = false;
    
    try {
        zOut = createZipOutputStream();
        initZipOutputStream(zOut);
        
        addResourcesToArchive(fss, state, zOut);
        addExistingResources(renamedFile, zOut);
        
        finalizeZipOutputStream(zOut);
        handleSuccessfulUpdate(renamedFile);
        success = true;
        
    } catch (IOException ioe) {
        handleZipException(ioe, renamedFile);
        throw new BuildException("IO error during zip process", ioe, getLocation()); // Added to satisfy compiler
    } finally {
        try {
            closeZout(zOut, success);
        } catch (IOException e) {
            throw new BuildException("Error closing zip output stream", e, getLocation());
        }
        cleanUp();
    }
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
    return zOut;
}

private void addResourcesToArchive(ResourceCollection[] fss, ArchiveState state, ZipOutputStream zOut) throws IOException {
    Resource[][] addThem = state.getResourcesToAdd();
    for (int i = 0; i < fss.length; i++) {
        if (addThem[i].length != 0) {
            addResources(fss[i], addThem[i], zOut);
        }
    }
}

private void addExistingResources(File renamedFile, ZipOutputStream zOut) throws IOException {
    if (doUpdate) {
        addingNewFiles = false;
        addOldResources(renamedFile, zOut);
    }
    
    if (zOut != null) {
        zOut.setComment(comment);
    }
}

private void addOldResources(File renamedFile, ZipOutputStream zOut) throws IOException {
    ZipFileSet oldFiles = new ZipFileSet();
    oldFiles.setProject(getProject());
    oldFiles.setSrc(renamedFile);
    oldFiles.setDefaultexcludes(false);
    
    excludeAddedFiles(oldFiles);
    
    DirectoryScanner ds = oldFiles.getDirectoryScanner(getProject());
    ((ZipScanner) ds).setEncoding(encoding);
    
    Resource[] resources = getRemainingResources(ds);
    addResources(oldFiles, resources, zOut);
}

private void excludeAddedFiles(ZipFileSet oldFiles) {
    final int addSize = addedFiles.size();
    for (int i = 0; i < addSize; i++) {
        PatternSet.NameEntry ne = oldFiles.createExclude();
        ne.setName((String) addedFiles.elementAt(i));
    }
}

private Resource[] getRemainingResources(DirectoryScanner ds) {
    String[] files = ds.getIncludedFiles();
    Resource[] fileResources = new Resource[files.length];
    for (int i = 0; i < files.length; i++) {
        fileResources[i] = ds.getResource(files[i]);
    }
    
    if (!doFilesonly) {
        String[] dirs = ds.getIncludedDirectories();
        Resource[] dirResources = new Resource[dirs.length];
        for (int i = 0; i < dirs.length; i++) {
            dirResources[i] = ds.getResource(dirs[i]);
        }
        
        Resource[] allResources = new Resource[fileResources.length + dirResources.length];
        System.arraycopy(dirResources, 0, allResources, 0, dirResources.length);
        System.arraycopy(fileResources, 0, allResources, dirResources.length, fileResources.length);
        return allResources;
    }
    
    return fileResources;
}

private void handleSuccessfulUpdate(File renamedFile) {
    if (doUpdate && renamedFile != null) {
        if (!renamedFile.delete()) {
            log("Warning: unable to delete temporary file " + renamedFile.getName(), Project.MSG_WARN);
        }
    }
}

private void handleZipException(IOException ioe, File renamedFile) throws BuildException {
    String msg = "Problem creating " + archiveType + ": " + ioe.getMessage();
    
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