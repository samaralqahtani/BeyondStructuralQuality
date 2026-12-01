public void executeMain() throws BuildException {
    checkAttributesAndElements();
    
    // Renamed version of original file, if it exists
    File renamedFile = null;
    addingNewFiles = true;

    processDoUpdate();
    processGroupFilesets();

    ResourceCollection[] resourceCollections = collectResourceCollections();
    boolean success = false;
    
    try {
        ArchiveState state = getResourcesToAdd(resourceCollections, zipFile, false);

        // quick exit if the target is up to date
        if (!state.isOutOfDate()) {
            return;
        }

        prepareOutputDirectory();
        
        updatedFile = true;
        if (!zipFile.exists() && state.isWithoutAnyResources()) {
            createEmptyZip(zipFile);
            return;
        }
        
        Resource[][] addThem = state.getResourcesToAdd();

        if (doUpdate) {
            renamedFile = renameFile();
        }

        success = performArchiveCreation(resourceCollections, addThem, renamedFile);
    } catch (IOException ioe) {
        handleArchiveCreationError(ioe, renamedFile);
    } finally {
        cleanUp();
    }
}

private ResourceCollection[] collectResourceCollections() {
    Vector<ResourceCollection> vfss = new Vector<>();
    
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

private void prepareOutputDirectory() {
    File parent = zipFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
        throw new BuildException("Failed to create missing parent"
                                 + " directory for " + zipFile);
    }
}

private boolean performArchiveCreation(ResourceCollection[] resourceCollections, 
                                      Resource[][] addThem, 
                                      File renamedFile) throws IOException {
    boolean success = false;
    
    String action = doUpdate ? "Updating " : "Building ";
    if (!skipWriting) {
        log(action + archiveType + ": " + zipFile.getAbsolutePath());
    }

    ZipOutputStream zOut = null;
    try {
        zOut = createZipOutputStream();
        initZipOutputStream(zOut);

        // Add the explicit resource collections to the archive.
        for (int i = 0; i < resourceCollections.length; i++) {
            if (addThem[i].length != 0) {
                addResources(resourceCollections[i], addThem[i], zOut);
            }
        }

        if (doUpdate) {
            addExistingFiles(zOut, renamedFile);
        }
        
        if (zOut != null) {
            zOut.setComment(comment);
        }
        finalizeZipOutputStream(zOut);

        // If we've been successful on an update, delete the temporary file
        if (doUpdate) {
            if (!renamedFile.delete()) {
                log("Warning: unable to delete temporary file "
                    + renamedFile.getName(), Project.MSG_WARN);
            }
        }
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

private void addExistingFiles(ZipOutputStream zOut, File renamedFile) throws IOException {
    addingNewFiles = false;
    ZipFileSet oldFiles = new ZipFileSet();
    oldFiles.setProject(getProject());
    oldFiles.setSrc(renamedFile);
    oldFiles.setDefaultexcludes(false);

    final int addSize = addedFiles.size();
    for (int i = 0; i < addSize; i++) {
        PatternSet.NameEntry ne = oldFiles.createExclude();
        ne.setName((String) addedFiles.elementAt(i));
    }
    
    DirectoryScanner ds = oldFiles.getDirectoryScanner(getProject());
    ((ZipScanner) ds).setEncoding(encoding);

    String[] files = ds.getIncludedFiles();
    Resource[] fileResources = new Resource[files.length];
    for (int i = 0; i < files.length; i++) {
        fileResources[i] = ds.getResource(files[i]);
    }

    Resource[] allResources = fileResources;
    if (!doFilesonly) {
        String[] directories = ds.getIncludedDirectories();
        Resource[] dirResources = new Resource[directories.length];
        for (int i = 0; i < directories.length; i++) {
            dirResources[i] = ds.getResource(directories[i]);
        }
        allResources = new Resource[fileResources.length + dirResources.length];
        System.arraycopy(dirResources, 0, allResources, 0, dirResources.length);
        System.arraycopy(fileResources, 0, allResources, dirResources.length, fileResources.length);
    }
    
    addResources(oldFiles, allResources, zOut);
}

private void handleArchiveCreationError(IOException ioe, File renamedFile) {
    String msg = "Problem creating " + archiveType + ": " + ioe.getMessage();

    // delete a bogus ZIP file (but only if it's not the original one)
    if ((!doUpdate || renamedFile != null) && !zipFile.delete()) {
        msg += " (and the archive is probably corrupt but I could not "
            + "delete it)";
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