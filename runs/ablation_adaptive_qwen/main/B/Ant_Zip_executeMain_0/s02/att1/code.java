public void executeMain() throws BuildException {
    checkAttributesAndElements();
    processDoUpdate();
    processGroupFilesets();

    ResourceCollection[] resourceCollections = prepareResourceCollections();
    
    boolean success = false;
    File renamedFile = null;
    addingNewFiles = true;

    try {
        ArchiveState state = getResourcesToAdd(resourceCollections, zipFile, false);
        
        if (!state.isOutOfDate()) {
            return;
        }

        prepareDestinationDirectory();
        
        if (shouldCreateEmptyArchive(state)) {
            return;
        }

        updatedFile = true;
        Resource[][] resourcesToAdd = state.getResourcesToAdd();

        if (doUpdate) {
            renamedFile = renameFile();
        }

        logArchiveAction();

        ZipOutputStream zOut = createZipOutputStream();
        try {
            initZipOutputStream(zOut);
            addResourcesToArchive(resourceCollections, resourcesToAdd, zOut);
            
            if (doUpdate) {
                addExistingFiles(renamedFile, zOut);
            }
            
            finalizeZipOutputStream(zOut);
            success = handleSuccess(renamedFile);
            
        } finally {
            closeZout(zOut, success);
        }
    } catch (IOException ioe) {
        handleIOException(ioe, renamedFile);
    } finally {
        cleanUp();
    }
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

private void prepareDestinationDirectory() {
    File parent = zipFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
        throw new BuildException("Failed to create missing parent directory for " + zipFile);
    }
}

private boolean shouldCreateEmptyArchive(ArchiveState state) {
    if (!zipFile.exists() && state.isWithoutAnyResources()) {
        createEmptyZip(zipFile);
        return true;
    }
    return false;
}

private void logArchiveAction() {
    String action = doUpdate ? "Updating " : "Building ";
    if (!skipWriting) {
        log(action + archiveType + ": " + zipFile.getAbsolutePath());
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

private void addResourcesToArchive(ResourceCollection[] resourceCollections, 
                                  Resource[][] resourcesToAdd, 
                                  ZipOutputStream zOut) throws IOException {
    for (int i = 0; i < resourceCollections.length; i++) {
        if (resourcesToAdd[i].length != 0) {
            addResources(resourceCollections[i], resourcesToAdd[i], zOut);
        }
    }
}

private void addExistingFiles(File renamedFile, ZipOutputStream zOut) throws IOException {
    addingNewFiles = false;
    ZipFileSet oldFiles = createOldFilesSet(renamedFile);
    
    DirectoryScanner ds = oldFiles.getDirectoryScanner(getProject());
    ((ZipScanner) ds).setEncoding(encoding);

    Resource[] resources = getFilteredResources(ds);
    addResources(oldFiles, resources, zOut);
}

private ZipFileSet createOldFilesSet(File renamedFile) {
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

private Resource[] getFilteredResources(DirectoryScanner ds) {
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
        
        Resource[] allResources = new Resource[dirResources.length + fileResources.length];
        System.arraycopy(dirResources, 0, allResources, 0, dirResources.length);
        System.arraycopy(fileResources, 0, allResources, dirResources.length, fileResources.length);
        return allResources;
    }
    
    return fileResources;
}

private boolean handleSuccess(File renamedFile) {
    if (doUpdate && !renamedFile.delete()) {
        log("Warning: unable to delete temporary file " + renamedFile.getName(), Project.MSG_WARN);
    }
    return true;
}

private void handleIOException(IOException ioe, File renamedFile) {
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