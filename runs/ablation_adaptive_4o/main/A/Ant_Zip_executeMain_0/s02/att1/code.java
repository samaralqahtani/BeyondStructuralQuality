public void executeMain() throws BuildException {
    checkAttributesAndElements();

    addingNewFiles = true;
    processDoUpdate();
    processGroupFilesets();

    ResourceCollection[] fileSets = collectFileSets();
    boolean success = false;
    File renamedFile = null;

    try {
        ArchiveState state = getResourcesToAdd(fileSets, zipFile, false);

        if (!state.isOutOfDate()) {
            return;
        }

        ensureParentDirectoryExists(zipFile);

        updatedFile = true;

        if (!zipFile.exists() && state.isWithoutAnyResources()) {
            createEmptyZip(zipFile);
            return;
        }

        Resource[][] resourcesToAdd = state.getResourcesToAdd();

        if (doUpdate) {
            renamedFile = renameFile();
        }

        if (!skipWriting) {
            log((doUpdate ? "Updating " : "Building ") + archiveType + ": " + zipFile.getAbsolutePath());
        }

        try (ZipOutputStream zOut = createZipOutputStream()) {
            initZipOutputStream(zOut);
            addResourcesToArchive(fileSets, resourcesToAdd, zOut);

            if (doUpdate) {
                addOldFilesToArchive(renamedFile, zOut);
            }

            if (zOut != null) {
                zOut.setComment(comment);
            }

            finalizeZipOutputStream(zOut);

            if (doUpdate && renamedFile != null && !renamedFile.delete()) {
                log("Warning: unable to delete temporary file " + renamedFile.getName(), Project.MSG_WARN);
            }

            success = true;
        }
    } catch (IOException ioe) {
        handleIOException(ioe, renamedFile);
    } finally {
        cleanUp();
    }
}

private ResourceCollection[] collectFileSets() {
    Vector<ResourceCollection> vfss = new Vector<>();

    if (baseDir != null) {
        FileSet fs = (FileSet) getImplicitFileSet().clone();
        fs.setDir(baseDir);
        vfss.addElement(fs);
    }

    for (Object resource : resources) {
        vfss.addElement((ResourceCollection) resource);
    }

    ResourceCollection[] fileSets = new ResourceCollection[vfss.size()];
    vfss.copyInto(fileSets);
    return fileSets;
}

private void ensureParentDirectoryExists(File file) throws BuildException {
    File parent = file.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
        throw new BuildException("Failed to create missing parent directory for " + file);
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

private void addResourcesToArchive(ResourceCollection[] fileSets, Resource[][] resourcesToAdd, ZipOutputStream zOut) throws IOException {
    for (int i = 0; i < fileSets.length; i++) {
        if (resourcesToAdd[i].length != 0) {
            addResources(fileSets[i], resourcesToAdd[i], zOut);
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

    Resource[] oldResources = collectOldResources(ds);
    addResources(oldFiles, oldResources, zOut);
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

        Resource[] allResources = new Resource[fileResources.length + dirResources.length];
        System.arraycopy(dirResources, 0, allResources, 0, dirResources.length);
        System.arraycopy(fileResources, 0, allResources, dirResources.length, fileResources.length);
        return allResources;
    }

    return fileResources;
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