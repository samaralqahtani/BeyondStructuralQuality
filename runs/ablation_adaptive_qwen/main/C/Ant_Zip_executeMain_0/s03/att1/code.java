public void executeMain() throws BuildException {
    checkAttributesAndElements();
    processDoUpdate();
    processGroupFilesets();

    ResourceCollection[] resourceCollections = prepareResourceCollections();
    ArchiveState state = getResourcesToAdd(resourceCollections, zipFile, false);

    if (!state.isOutOfDate()) {
        return;
    }

    handleParentDirectory();
    
    if (shouldCreateEmptyZip(state)) {
        return;
    }

    File renamedFile = handleUpdateMode();
    performZipOperation(resourceCollections, state, renamedFile);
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

private void handleParentDirectory() {
    File parent = zipFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
        throw new BuildException("Failed to create missing parent directory for " + zipFile);
    }
    updatedFile = true;
}

private boolean shouldCreateEmptyZip(ArchiveState state) {
    if (!zipFile.exists() && state.isWithoutAnyResources()) {
        createEmptyZip(zipFile);
        return true;
    }
    return false;
}

private File handleUpdateMode() {
    addingNewFiles = true;
    if (doUpdate) {
        return renameFile();
    }
    return null;
}

private void performZipOperation(ResourceCollection[] resourceCollections, 
                                 ArchiveState state, File renamedFile) {
    String action = doUpdate ? "Updating " : "Building ";
    if (!skipWriting) {
        log(action + archiveType + ": " + zipFile.getAbsolutePath());
    }

    ZipOutputStream zOut = null;
    boolean success = false;
    
    try {
        zOut = initializeZipOutputStream();
        initZipOutputStream(zOut);

        addResourcesToArchive(resourceCollections, state, zOut);
        addExistingResourcesToUpdate(renamedFile, zOut);
        
        if (zOut != null) {
            zOut.setComment(comment);
        }
        finalizeZipOutputStream(zOut);
        cleanupUpdateFiles(renamedFile);
        success = true;
        
    } catch (IOException ioe) {
        handleZipException(ioe, renamedFile);
    } finally {
        closeZout(zOut, success);
        cleanUp();
    }
}

private ZipOutputStream initializeZipOutputStream() throws IOException {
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

private void addResourcesToArchive(ResourceCollection[] resourceCollections,
                                  ArchiveState state, 
                                  ZipOutputStream zOut) throws IOException {
    Resource[][] addThem = state.getResourcesToAdd();
    for (int i = 0; i < resourceCollections.length; i++) {
        if (addThem[i].length != 0) {
            addResources(resourceCollections[i], addThem[i], zOut);
        }
    }
}

private void addExistingResourcesToUpdate(File renamedFile, ZipOutputStream zOut) 
        throws IOException {
    if (!doUpdate || renamedFile == null) {
        return;
    }
    
    addingNewFiles = false;
    ZipFileSet oldFiles = createOldFilesFileSet(renamedFile);
    Resource[] resourcesToAdd = getRemainingResources(oldFiles);
    addResources(oldFiles, resourcesToAdd, zOut);
}

private ZipFileSet createOldFilesFileSet(File renamedFile) {
    ZipFileSet oldFiles = new ZipFileSet();
    oldFiles.setProject(getProject());
    oldFiles.setSrc(renamedFile);
    oldFiles.setDefaultexcludes(false);

    final int addSize = addedFiles.size();
    for (int i = 0; i < addSize; i++) {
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

private void cleanupUpdateFiles(File renamedFile) {
    if (!doUpdate || renamedFile == null) {
        return;
    }
    
    if (!renamedFile.delete()) {
        log("Warning: unable to delete temporary file " + renamedFile.getName(), Project.MSG_WARN);
    }
}

private void handleZipException(IOException ioe, File renamedFile) {
    String msg = "Problem creating " + archiveType + ": " + ioe.getMessage();

    // delete a bogus ZIP file (but only if it's not the original one)
    if ((!doUpdate || renamedFile != null) && !zipFile.delete()) {
        msg += " (and the archive is probably corrupt but I could not delete it)";
    }

    if (doUpdate && renamedFile != null) {
        try {
            FILE_UTILS.rename(renamedFile, zipFile);
        } catch (IOException e) {
            msg += " (and I couldn't rename the temporary file " 
                   + renamedFile.getName() + " back)";
        }
    }

    throw new BuildException(msg, ioe, getLocation());
}