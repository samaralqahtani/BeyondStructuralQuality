public void executeMain() throws BuildException {
    checkAttributesAndElements();
    
    File renamedFile = null;
    addingNewFiles = true;

    processDoUpdate();
    processGroupFilesets();

    ResourceCollection[] fss = collectResourceCollections();
    
    boolean success = false;
    try {
        ArchiveState state = getResourcesToAdd(fss, zipFile, false);
        
        if (!state.isOutOfDate()) {
            return;
        }

        prepareDestinationDirectory();
        
        if (shouldCreateEmptyArchive(state)) {
            return;
        }

        Resource[][] addThem = state.getResourcesToAdd();
        
        if (doUpdate) {
            renamedFile = renameFile();
        }

        logArchiveAction();

        success = performZipOperation(fss, addThem, renamedFile);
        
        if (doUpdate && !success) {
            restoreOriginalFile(renamedFile);
        }
        
    } catch (IOException ioe) {
        handleZipException(ioe, renamedFile);
    } finally {
        cleanUp();
    }
}

private ResourceCollection[] collectResourceCollections() {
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

private void prepareDestinationDirectory() throws BuildException {
    File parent = zipFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
        throw new BuildException("Failed to create missing parent directory for " + zipFile);
    }
    updatedFile = true;
}

private boolean shouldCreateEmptyArchive(ArchiveState state) throws BuildException {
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

private boolean performZipOperation(ResourceCollection[] fss, Resource[][] addThem, File renamedFile) 
        throws IOException {
    ZipOutputStream zOut = null;
    boolean success = false;
    
    try {
        zOut = createZipOutputStream();
        initZipOutputStream(zOut);

        addResourcesToArchive(fss, addThem, zOut);
        
        if (doUpdate) {
            addExistingResources(renamedFile, zOut);
        }
        
        finalizeArchive(zOut);
        success = true;
        
    } finally {
        closeZout(zOut, success);
    }
    
    return success;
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

private void addResourcesToArchive(ResourceCollection[] fss, Resource[][] addThem, ZipOutputStream zOut) 
        throws IOException {
    for (int i = 0; i < fss.length; i++) {
        if (addThem[i].length != 0) {
            addResources(fss[i], addThem[i], zOut);
        }
    }
}

private void addExistingResources(File renamedFile, ZipOutputStream zOut) throws IOException {
    addingNewFiles = false;
    ZipFileSet oldFiles = createOldFilesSet(renamedFile);
    
    DirectoryScanner ds = oldFiles.getDirectoryScanner(getProject());
    ((ZipScanner) ds).setEncoding(encoding);

    Resource[] existingResources = getExistingResources(ds);
    addResources(oldFiles, existingResources, zOut);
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

private Resource[] getExistingResources(DirectoryScanner ds) {
    String[] files = ds.getIncludedFiles();
    Resource[] fileResources = new Resource[files.length];
    for (int i = 0; i < files.length; i++) {
        fileResources[i] = ds.getResource(files[i]);
    }

    if (doFilesonly) {
        return fileResources;
    }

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

private void finalizeArchive(ZipOutputStream zOut) throws IOException {
    if (zOut != null) {
        zOut.setComment(comment);
    }
    finalizeZipOutputStream(zOut);
    
    if (doUpdate) {
        File renamedFile = new File(zipFile.getParentFile(), zipFile.getName() + ".tmp");
        if (!renamedFile.delete()) {
            log("Warning: unable to delete temporary file " + renamedFile.getName(), Project.MSG_WARN);
        }
    }
}

private void restoreOriginalFile(File renamedFile) {
    if (renamedFile != null) {
        try {
            FILE_UTILS.rename(renamedFile, zipFile);
        } catch (IOException e) {
            log("Warning: couldn't rename temporary file " + renamedFile.getName() + " back", Project.MSG_WARN);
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