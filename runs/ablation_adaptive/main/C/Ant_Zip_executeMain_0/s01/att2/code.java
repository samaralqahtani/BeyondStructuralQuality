public void executeMain() throws BuildException {
    checkAttributesAndElements();
    File renamedFile = null;
    addingNewFiles = true;

    processDoUpdate();
    processGroupFilesets();

    ResourceCollection[] fss = collectFilesets();

    try {
        ArchiveState state = getResourcesToAdd(fss, zipFile, false);

        if (!state.isOutOfDate()) {
            return;
        }

        createParentDirectory();

        updatedFile = true;
        if (!zipFile.exists() && state.isWithoutAnyResources()) {
            createEmptyZip(zipFile);
            return;
        }
        Resource[][] addThem = state.getResourcesToAdd();

        if (doUpdate) {
            renamedFile = renameFile();
        }

        logAction();

        ZipOutputStream zOut = null;
        try {
            if (!skipWriting) {
                zOut = initializeZipOutputStream();
            }
            initZipOutputStream(zOut);

            addResourcesToArchive(fss, addThem, zOut);

            if (doUpdate) {
                addOldFilesToArchive(renamedFile, zOut);
            }
            if (zOut != null) {
                zOut.setComment(comment);
            }
            finalizeZipOutputStream(zOut);

            if (doUpdate) {
                deleteRenamedFile(renamedFile);
            }
        } finally {
            closeZout(zOut, success);
        }
    } catch (IOException ioe) {
        handleIOException(ioe, renamedFile);
    } finally {
        cleanUp();
    }
}

private ResourceCollection[] collectFilesets() {
    Vector<ResourceCollection> vfss = new Vector<>();
    if (baseDir != null) {
        FileSet fs = (FileSet) getImplicitFileSet().clone();
        fs.setDir(baseDir);
        vfss.addElement(fs);
    }
    vfss.addAll(resources);
    return vfss.toArray(new ResourceCollection[0]);
}

private void createParentDirectory() throws BuildException {
    File parent = zipFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
        throw new BuildException("Failed to create missing parent directory for " + zipFile);
    }
}

private ZipOutputStream initializeZipOutputStream() throws IOException {
    ZipOutputStream zOut = new ZipOutputStream(zipFile);
    zOut.setEncoding(encoding);
    zOut.setUseLanguageEncodingFlag(useLanguageEncodingFlag);
    zOut.setCreateUnicodeExtraFields(createUnicodeExtraFields.getPolicy());
    zOut.setFallbackToUTF8(fallBackToUTF8);
    zOut.setMethod(doCompress ? ZipOutputStream.DEFLATED : ZipOutputStream.STORED);
    zOut.setLevel(level);
    return zOut;
}

private void addResourcesToArchive(ResourceCollection[] fss, Resource[][] addThem, ZipOutputStream zOut) throws IOException {
    for (int i = 0; i < fss.length; i++) {
        if (addThem[i].length != 0) {
            addResources(fss[i], addThem[i], zOut);
        }
    }
}

private void addOldFilesToArchive(File renamedFile, ZipOutputStream zOut) throws IOException {
    addingNewFiles = false;
    ZipFileSet oldFiles = new ZipFileSet();
    oldFiles.setProject(getProject());
    oldFiles.setSrc(renamedFile);
    oldFiles.setDefaultexcludes(false);

    for (Object addedFile : addedFiles) {
        PatternSet.NameEntry ne = oldFiles.createExclude();
        ne.setName((String) addedFile);
    }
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
    addResources(oldFiles, r, zOut);
}

private void deleteRenamedFile(File renamedFile) {
    if (!renamedFile.delete()) {
        log("Warning: unable to delete temporary file " + renamedFile.getName(), Project.MSG_WARN);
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

private void logAction() {
    String action = doUpdate ? "Updating " : "Building ";
    if (!skipWriting) {
        log(action + archiveType + ": " + zipFile.getAbsolutePath());
    }
}