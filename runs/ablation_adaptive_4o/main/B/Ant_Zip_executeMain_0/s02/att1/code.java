public void executeMain() throws BuildException {
    checkAttributesAndElements();

    File renamedFile = null;
    addingNewFiles = true;

    processDoUpdate();
    processGroupFilesets();

    ResourceCollection[] resourceCollections = collectResourceCollections();

    try {
        ArchiveState archiveState = getResourcesToAdd(resourceCollections, zipFile, false);

        if (!archiveState.isOutOfDate()) {
            return;
        }

        prepareOutputDirectory();

        updatedFile = true;
        if (shouldCreateEmptyZip(archiveState)) {
            createEmptyZip(zipFile);
            return;
        }

        Resource[][] resourcesToAdd = archiveState.getResourcesToAdd();

        if (doUpdate) {
            renamedFile = renameFile();
        }

        logAction();

        try (ZipOutputStream zOut = initializeZipOutputStream()) {
            addResourcesToZip(resourceCollections, resourcesToAdd, zOut);

            if (doUpdate) {
                addOldResourcesToZip(renamedFile, zOut);
            }

            finalizeZipOutputStream(zOut);

            if (doUpdate) {
                deleteTemporaryFile(renamedFile);
            }
        }
    } catch (IOException ioe) {
        handleIOException(ioe, renamedFile);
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
    for (int i = 0; i < resources.size(); i++) {
        vfss.addElement(resources.elementAt(i));
    }
    ResourceCollection[] resourceCollections = new ResourceCollection[vfss.size()];
    vfss.copyInto(resourceCollections);
    return resourceCollections;
}

private void prepareOutputDirectory() throws BuildException {
    File parent = zipFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
        throw new BuildException("Failed to create missing parent directory for " + zipFile);
    }
}

private boolean shouldCreateEmptyZip(ArchiveState archiveState) {
    return !zipFile.exists() && archiveState.isWithoutAnyResources();
}

private void logAction() {
    if (!skipWriting) {
        String action = doUpdate ? "Updating " : "Building ";
        log(action + archiveType + ": " + zipFile.getAbsolutePath());
    }
}

private ZipOutputStream initializeZipOutputStream() throws IOException {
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
    initZipOutputStream(zOut);
    return zOut;
}

private void addResourcesToZip(ResourceCollection[] resourceCollections, Resource[][] resourcesToAdd, ZipOutputStream zOut) throws IOException {
    for (int i = 0; i < resourceCollections.length; i++) {
        if (resourcesToAdd[i].length != 0) {
            addResources(resourceCollections[i], resourcesToAdd[i], zOut);
        }
    }
}

private void addOldResourcesToZip(File renamedFile, ZipOutputStream zOut) throws IOException {
    addingNewFiles = false;
    ZipFileSet oldFiles = createOldFileSet(renamedFile);

    DirectoryScanner ds = oldFiles.getDirectoryScanner(getProject());
    ((ZipScanner) ds).setEncoding(encoding);

    Resource[] oldResources = collectOldResources(ds);
    addResources(oldFiles, oldResources, zOut);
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
    Resource[] resources = new Resource[files.length];
    for (int i = 0; i < files.length; i++) {
        resources[i] = ds.getResource(files[i]);
    }

    if (!doFilesonly) {
        String[] dirs = ds.getIncludedDirectories();
        Resource[] dirResources = new Resource[dirs.length];
        for (int i = 0; i < dirs.length; i++) {
            dirResources[i] = ds.getResource(dirs[i]);
        }
        resources = mergeResources(resources, dirResources);
    }
    return resources;
}

private Resource[] mergeResources(Resource[] resources, Resource[] additionalResources) {
    Resource[] merged = new Resource[resources.length + additionalResources.length];
    System.arraycopy(additionalResources, 0, merged, 0, additionalResources.length);
    System.arraycopy(resources, 0, merged, additionalResources.length, resources.length);
    return merged;
}

private void deleteTemporaryFile(File renamedFile) {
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