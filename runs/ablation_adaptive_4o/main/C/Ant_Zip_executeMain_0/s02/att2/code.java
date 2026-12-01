public void executeMain() throws BuildException {
    checkAttributesAndElements();
    addingNewFiles = true;

    processDoUpdate();
    processGroupFilesets();

    Vector vfss = collectFileSets();
    ResourceCollection[] fss = convertToResourceCollections(vfss);

    ZipOutputStream zOut = null;
    File renamedFile = null;

    try {
        ArchiveState state = getResourcesToAdd(fss, zipFile, false);

        if (!state.isOutOfDate()) {
            return;
        }

        prepareZipFileParentDirectory();

        updatedFile = true;

        if (handleEmptyZip(state)) {
            return;
        }

        Resource[][] addThem = state.getResourcesToAdd();
        renamedFile = handleUpdateMode();

        if (!skipWriting) {
            log((doUpdate ? "Updating " : "Building ") + archiveType + ": " + zipFile.getAbsolutePath());
        }

        if (!skipWriting) {
            zOut = initializeZipOutputStream();
        }

        addResourcesToZip(fss, addThem, zOut);

        if (doUpdate) {
            addOldResourcesToZip(renamedFile, zOut);
        }

        if (zOut != null) {
            zOut.setComment(comment);
        }

        finalizeZipOutputStream(zOut);
        handleSuccessfulUpdate(renamedFile);

    } catch (IOException ioe) {
        handleIOException(ioe, renamedFile);
    } finally {
        closeZout(zOut);
        cleanUp();
    }
}

private Vector collectFileSets() {
    Vector vfss = new Vector();
    if (baseDir != null) {
        FileSet fs = (FileSet) getImplicitFileSet().clone();
        fs.setDir(baseDir);
        vfss.addElement(fs);
    }
    for (int i = 0; i < resources.size(); i++) {
        vfss.addElement(resources.elementAt(i));
    }
    return vfss;
}

private ResourceCollection[] convertToResourceCollections(Vector vfss) {
    ResourceCollection[] fss = new ResourceCollection[vfss.size()];
    vfss.copyInto(fss);
    return fss;
}

private void prepareZipFileParentDirectory() throws BuildException {
    File parent = zipFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
        throw new BuildException("Failed to create missing parent directory for " + zipFile);
    }
}

private boolean handleEmptyZip(ArchiveState state) throws BuildException {
    if (!zipFile.exists() && state.isWithoutAnyResources()) {
        createEmptyZip(zipFile);
        return true;
    }
    return false;
}

private File handleUpdateMode() throws IOException {
    if (doUpdate) {
        return renameFile();
    }
    return null;
}

private ZipOutputStream initializeZipOutputStream() throws IOException {
    ZipOutputStream zOut = new ZipOutputStream(zipFile);
    zOut.setEncoding(encoding);
    zOut.setUseLanguageEncodingFlag(useLanguageEncodingFlag);
    zOut.setCreateUnicodeExtraFields(createUnicodeExtraFields.getPolicy());
    zOut.setFallbackToUTF8(fallBackToUTF8);
    zOut.setMethod(doCompress ? ZipOutputStream.DEFLATED : ZipOutputStream.STORED);
    zOut.setLevel(level);
    initZipOutputStream(zOut);
    return zOut;
}

private void addResourcesToZip(ResourceCollection[] fss, Resource[][] addThem, ZipOutputStream zOut) throws IOException {
    for (int i = 0; i < fss.length; i++) {
        if (addThem[i].length != 0) {
            addResources(fss[i], addThem[i], zOut);
        }
    }
}

private void addOldResourcesToZip(File renamedFile, ZipOutputStream zOut) throws IOException {
    addingNewFiles = false;
    ZipFileSet oldFiles = createOldFileSet(renamedFile);
    DirectoryScanner ds = oldFiles.getDirectoryScanner(getProject());
    ((ZipScanner) ds).setEncoding(encoding);

    Resource[] resources = collectOldResources(ds);
    addResources(oldFiles, resources, zOut);
}

private ZipFileSet createOldFileSet(File renamedFile) {
    ZipFileSet oldFiles = new ZipFileSet();
    oldFiles.setProject(getProject());
    oldFiles.setSrc(renamedFile);
    oldFiles.setDefaultexcludes(false);

    for (int i = 0; i < addedFiles.size(); i++) {
        PatternSet.NameEntry ne = oldFiles.createExclude();
        ne.setName((String) addedFiles.elementAt(i));
    }
    return oldFiles;
}

private Resource[] collectOldResources(DirectoryScanner ds) {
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
        return mergeResources(fileResources, dirResources);
    }
    return fileResources;
}

private Resource[] mergeResources(Resource[] fileResources, Resource[] dirResources) {
    Resource[] allResources = new Resource[fileResources.length + dirResources.length];
    System.arraycopy(dirResources, 0, allResources, 0, dirResources.length);
    System.arraycopy(fileResources, 0, allResources, dirResources.length, fileResources.length);
    return allResources;
}

private void handleSuccessfulUpdate(File renamedFile) {
    if (doUpdate && renamedFile != null && !renamedFile.delete()) {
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

private void closeZout(ZipOutputStream zOut) {
    if (zOut != null) {
        try {
            zOut.close();
        } catch (IOException e) {
            log("Error closing ZipOutputStream: " + e.getMessage(), Project.MSG_WARN);
        }
    }
}