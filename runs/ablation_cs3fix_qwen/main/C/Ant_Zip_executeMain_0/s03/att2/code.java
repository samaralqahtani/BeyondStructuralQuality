public void executeMain() throws BuildException {
    checkAttributesAndElements();
    processDoUpdate();
    processGroupFilesets();

    ResourceCollection[] resourceCollections = prepareResourceCollections();
    
    boolean success = false;
    File renamedFile = null;
    addingNewFiles = true;

    try {
        ArchiveState state = processArchiveState(resourceCollections);
        if (!state.isOutOfDate()) {
            return;
        }

        prepareOutputDirectory();
        
        if (shouldCreateEmptyArchive(state)) {
            return;
        }

        Resource[][] resourcesToAdd = state.getResourcesToAdd();
        
        if (doUpdate) {
            renamedFile = renameFile();
        }

        ZipOutputStream zipStream = null;
        try {
            zipStream = createZipOutputStream();
            
            initZipOutputStream(zipStream);
            
            addResourcesToArchive(resourceCollections, resourcesToAdd, zipStream);
            
            if (doUpdate) {
                addExistingFiles(renamedFile, zipStream);
            }
            
            if (zipStream != null) {
                zipStream.setComment(comment);
            }
            finalizeZipOutputStream(zipStream);
            handleUpdateCleanup(renamedFile);
            success = true;
            
        } finally {
            closeZout(zipStream, success);
        }
    } catch (IOException e) {
        handleIOException(e, renamedFile);
        throw new BuildException("Problem creating " + archiveType + ": " + e.getMessage(), e, getLocation());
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

private ArchiveState processArchiveState(ResourceCollection[] resourceCollections) throws BuildException {
    return getResourcesToAdd(resourceCollections, zipFile, false);
}

private void prepareOutputDirectory() throws BuildException {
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

private ZipOutputStream createZipOutputStream() throws BuildException {
    if (skipWriting) {
        return null;
    }
    
    String action = doUpdate ? "Updating " : "Building ";
    log(action + archiveType + ": " + zipFile.getAbsolutePath());
    
    try {
        ZipOutputStream zOut = new ZipOutputStream(zipFile);
        zOut.setEncoding(encoding);
        zOut.setUseLanguageEncodingFlag(useLanguageEncodingFlag);
        zOut.setCreateUnicodeExtraFields(createUnicodeExtraFields.getPolicy());
        zOut.setFallbackToUTF8(fallBackToUTF8);
        zOut.setMethod(doCompress ? ZipOutputStream.DEFLATED : ZipOutputStream.STORED);
        zOut.setLevel(level);
        return zOut;
    } catch (IOException e) {
        throw new BuildException("Failed to create ZipOutputStream", e);
    }
}

private void addResourcesToArchive(ResourceCollection[] collections, 
                                  Resource[][] resourcesToAdd, 
                                  ZipOutputStream zipStream) throws IOException {
    for (int i = 0; i < collections.length; i++) {
        if (resourcesToAdd[i].length != 0) {
            addResources(collections[i], resourcesToAdd[i], zipStream);
        }
    }
}

private void addExistingFiles(File renamedFile, ZipOutputStream zipStream) throws BuildException {
    try {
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
            String[] dirs = ds.getIncludedDirectories();
            Resource[] dirResources = new Resource[dirs.length];
            for (int i = 0; i < dirs.length; i++) {
                dirResources[i] = ds.getResource(dirs[i]);
            }
            
            allResources = new Resource[dirResources.length + fileResources.length];
            System.arraycopy(dirResources, 0, allResources, 0, dirResources.length);
            System.arraycopy(fileResources, 0, allResources, dirResources.length, fileResources.length);
        }
        
        addResources(oldFiles, allResources, zipStream);
    } catch (IOException e) {
        throw new BuildException("Failed to add existing files", e);
    }
}

private void handleUpdateCleanup(File renamedFile) {
    if (doUpdate && renamedFile != null) {
        if (!renamedFile.delete()) {
            log("Warning: unable to delete temporary file " + renamedFile.getName(), Project.MSG_WARN);
        }
    }
}

private void handleIOException(IOException e, File renamedFile) {
    String msg = "Problem creating " + archiveType + ": " + e.getMessage();

    if ((!doUpdate || renamedFile != null) && !zipFile.delete()) {
        msg += " (and the archive is probably corrupt but I could not delete it)";
    }

    if (doUpdate && renamedFile != null) {
        try {
            FILE_UTILS.rename(renamedFile, zipFile);
        } catch (IOException renameException) {
            msg += " (and I couldn't rename the temporary file " + renamedFile.getName() + " back)";
        }
    }
}