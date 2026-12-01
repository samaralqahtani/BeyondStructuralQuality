public void executeMain() throws BuildException {
    checkAttributesAndElements();
    processDoUpdate();
    processGroupFilesets();

    ResourceCollection[] fss = prepareResourceCollections();
    
    try {
        ArchiveState state = getResourcesToAdd(fss, zipFile, false);
        
        if (!state.isOutOfDate()) {
            return;
        }

        prepareOutputDirectory();
        
        if (shouldCreateEmptyZip(state)) {
            createEmptyZip(zipFile);
            return;
        }

        File renamedFile = handleUpdateMode();
        logArchiveOperation(renamedFile);

        executeZipProcess(fss, state, renamedFile);
        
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

private void prepareOutputDirectory() throws BuildException {
    File parent = zipFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
        throw new BuildException("Failed to create missing parent directory for " + zipFile);
    }
    updatedFile = true;
}

private boolean shouldCreateEmptyZip(ArchiveState state) {
    return !zipFile.exists() && state.isWithoutAnyResources();
}

private File handleUpdateMode() throws BuildException {
    addingNewFiles = true;
    return doUpdate ? renameFile() : null;
}

private void logArchiveOperation(File renamedFile) {
    if (!skipWriting) {
        String action = doUpdate ? "Updating " : "Building ";
        log(action + archiveType + ": " + zipFile.getAbsolutePath());
    }
}

private void executeZipProcess(ResourceCollection[] fss, ArchiveState state, File renamedFile) 
        throws IOException, BuildException {
    ZipOutputStream zOut = null;
    boolean success = false;
    
    try {
        zOut = createZipOutputStream();
        initZipOutputStream(zOut);
        
        addResourcesToArchive(fss, state, zOut);
        
        if (doUpdate) {
            addExistingResources(renamedFile, zOut);
        }
        
        if (zOut != null) {
            zOut.setComment(comment);
        }
        finalizeZipOutputStream(zOut);
        
        cleanupTemporaryFile(renamedFile);
        success = true;
        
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

private void addResourcesToArchive(ResourceCollection[] fss, ArchiveState state, ZipOutputStream zOut) 
        throws IOException {
    Resource[][] addThem = state.getResourcesToAdd();
    for (int i = 0; i < fss.length; i++) {
        if (addThem[i].length != 0) {
            addResources(fss[i], addThem[i], zOut);
        }
    }
}

private void addExistingResources(File renamedFile, ZipOutputStream zOut) 
        throws IOException {
    addingNewFiles = false;
    ZipFileSet oldFiles = createOldFilesSet(renamedFile);
    
    Resource[] r = getIncludedResources(oldFiles);
    addResources(oldFiles, r, zOut);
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
    
    DirectoryScanner ds = oldFiles.getDirectoryScanner(getProject());
    ((ZipScanner) ds).setEncoding(encoding);
    return oldFiles;
}

private Resource[] getIncludedResources(ZipFileSet oldFiles) throws IOException {
    DirectoryScanner ds = oldFiles.getDirectoryScanner(getProject());
    ((ZipScanner) ds).setEncoding(encoding);

    String[] f = ds.getIncludedFiles();
    Resource[] r = new Resource[f.length];
    for (int i = 0; i < f.length; i++) {
        r[i] = ds.getResource(f[i]);
    }

    if (!doFilesonly) {
        String[] d = ds.getIncludedDirectories();
        Resource[] dr = new Resource[d.length];
        for (int i = 0; i < d.length; i++) {
            dr[i] = ds.getResource(d[i]);
        }
        Resource[] tmp = r;
        r = new Resource[tmp.length + dr.length];
        System.arraycopy(dr, 0, r, 0, dr.length);
        System.arraycopy(tmp, 0, r, dr.length, tmp.length);
    }
    
    return r;
}

private void cleanupTemporaryFile(File renamedFile) {
    if (doUpdate && renamedFile != null) {
        if (!renamedFile.delete()) {
            log("Warning: unable to delete temporary file " + renamedFile.getName(), Project.MSG_WARN);
        }
    }
}

private void handleIOException(IOException ioe, File renamedFile) throws BuildException {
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