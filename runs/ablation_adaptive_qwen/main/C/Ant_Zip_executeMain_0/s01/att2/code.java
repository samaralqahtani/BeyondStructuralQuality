public void executeMain() throws BuildException {
    checkAttributesAndElements();
    processDoUpdate();
    processGroupFilesets();

    ResourceCollection[] fss = collectResourceCollections();
    boolean success = false;
    File renamedFile = null;
    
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
        renamedFile = prepareForUpdateIfNeeded();

        logArchiveAction();
        
        success = performArchiving(fss, addThem, renamedFile);
        
        cleanupTemporaryFile(renamedFile, success);
        
    } catch (IOException ioe) {
        handleIOException(ioe, renamedFile);
        return; // Never reached, but required for compilation
    } finally {
        cleanUp();
    }
}

private ResourceCollection[] collectResourceCollections() {
    Vector vfss = new Vector();
    addingNewFiles = true;
    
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
    updatedFile = true;
}

private boolean shouldCreateEmptyArchive(ArchiveState state) {
    if (!zipFile.exists() && state.isWithoutAnyResources()) {
        try {
            createEmptyZip(zipFile);
        } catch (BuildException e) {
            throw e;
        } catch (Exception e) {
            throw new BuildException("Error creating empty archive", e);
        }
        return true;
    }
    return false;
}

private File prepareForUpdateIfNeeded() {
    return doUpdate ? renameFile() : null;
}

private void logArchiveAction() {
    String action = doUpdate ? "Updating " : "Building ";
    if (!skipWriting) {
        log(action + archiveType + ": " + zipFile.getAbsolutePath());
    }
}

private boolean performArchiving(ResourceCollection[] fss, Resource[][] addThem, File renamedFile) 
        throws IOException {
    ZipOutputStream zOut = null;
    boolean success = false;
    
    try {
        zOut = createZipOutputStream();
        initZipOutputStream(zOut);

        addResourcesToArchive(fss, addThem, zOut);
        addExistingResourcesIfNeeded(renamedFile, zOut);

        if (zOut != null) {
            zOut.setComment(comment);
        }
        finalizeZipOutputStream(zOut);
        
        success = true;
        return success;
        
    } finally {
        closeZout(zOut, success);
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

private void addResourcesToArchive(ResourceCollection[] fss, Resource[][] addThem, 
                                   ZipOutputStream zOut) throws IOException {
    for (int i = 0; i < fss.length; i++) {
        if (addThem[i].length != 0) {
            addResources(fss[i], addThem[i], zOut);
        }
    }
}

private void addExistingResourcesIfNeeded(File renamedFile, ZipOutputStream zOut) 
        throws IOException {
    if (!doUpdate || renamedFile == null) {
        return;
    }
    
    addingNewFiles = false;
    ZipFileSet oldFiles = createOldFilesFileSet(renamedFile);
    Resource[] existingResources = getExistingResources(oldFiles);
    addResources(oldFiles, existingResources, zOut);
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

private Resource[] getExistingResources(ZipFileSet oldFiles) {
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

private void cleanupTemporaryFile(File renamedFile, boolean success) {
    if (success && doUpdate && renamedFile != null) {
        if (!renamedFile.delete()) {
            log("Warning: unable to delete temporary file " + renamedFile.getName(), 
                Project.MSG_WARN);
        }
    }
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
            msg += " (and I couldn't rename the temporary file " 
                   + renamedFile.getName() + " back)";
        }
    }

    throw new BuildException(msg, ioe, getLocation());
}