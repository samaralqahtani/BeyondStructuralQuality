public void executeMain() throws BuildException {
    checkAttributesAndElements();
    processDoUpdate();
    processGroupFilesets();

    ResourceCollection[] fss = collectResourceCollections();
    ArchiveState state = getResourcesToAdd(fss, zipFile, false);

    if (!state.isOutOfDate()) {
        return;
    }

    prepareDestinationDirectory();
    
    if (shouldCreateEmptyZip(state)) {
        createEmptyZip(zipFile);
        return;
    }

    File renamedFile = handleUpdateMode();
    performZipOperation(fss, state, renamedFile);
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

private void prepareDestinationDirectory() {
    File parent = zipFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
        throw new BuildException("Failed to create missing parent"
                                 + " directory for " + zipFile);
    }
    updatedFile = true;
}

private boolean shouldCreateEmptyZip(ArchiveState state) {
    return !zipFile.exists() && state.isWithoutAnyResources();
}

private File handleUpdateMode() {
    File renamedFile = null;
    addingNewFiles = true;
    if (doUpdate) {
        renamedFile = renameFile();
    }
    return renamedFile;
}

private void performZipOperation(ResourceCollection[] fss, ArchiveState state, File renamedFile) {
    String action = doUpdate ? "Updating " : "Building ";
    if (!skipWriting) {
        log(action + archiveType + ": " + zipFile.getAbsolutePath());
    }

    ZipOutputStream zOut = null;
    boolean success = false;
    try {
        zOut = createZipOutputStream();
        initZipOutputStream(zOut);
        addResourcesToArchive(fss, state, zOut);
        addExistingResourcesToUpdate(renamedFile, zOut);
        
        if (zOut != null) {
            zOut.setComment(comment);
        }
        finalizeZipOutputStream(zOut);
        handleUpdateCleanup(renamedFile);
        success = true;
    } catch (IOException ioe) {
        handleZipException(ioe, renamedFile);
        return; // Never reached, but required for compilation
    } finally {
        try {
            closeZout(zOut, success);
        } catch (IOException e) {
            throw new BuildException("Error closing zip output stream", e);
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

private void addExistingResourcesToUpdate(File renamedFile, ZipOutputStream zOut) throws IOException {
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
    DirectoryScanner ds = oldFiles.getDirectoryScanner(getProject());
    ((ZipScanner) ds).setEncoding(encoding);
    return oldFiles;
}

private Resource[] getExistingResources(ZipFileSet oldFiles) {
    DirectoryScanner ds = oldFiles.getDirectoryScanner(getProject());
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

private void handleUpdateCleanup(File renamedFile) {
    if (doUpdate && renamedFile != null) {
        if (!renamedFile.delete()) {
            log("Warning: unable to delete temporary file "
                + renamedFile.getName(), Project.MSG_WARN);
        }
    }
}

private void handleZipException(IOException ioe, File renamedFile) {
    String msg = "Problem creating " + archiveType + ": " + ioe.getMessage();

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