public void executeMain() throws BuildException {
    checkAttributesAndElements();

    File renamedFile = null;
    addingNewFiles = true;

    processDoUpdate();
    processGroupFilesets();

    ResourceCollection[] fileSets = collectFileSets();
    boolean success = false;

    try {
        ArchiveState state = getResourcesToAdd(fileSets, zipFile, false);

        if (!state.isOutOfDate()) {
            return;
        }

        prepareZipFile();

        updatedFile = true;
        if (!zipFile.exists() && state.isWithoutAnyResources()) {
            createEmptyZip(zipFile);
            return;
        }

        Resource[][] resourcesToAdd = state.getResourcesToAdd();
        if (doUpdate) {
            renamedFile = renameFile();
        }

        logAction(doUpdate ? "Updating " : "Building ");

        try (ZipOutputStream zOut = initializeZipOutputStream()) {
            addResourcesToZip(fileSets, resourcesToAdd, zOut);

            if (doUpdate) {
                addOldResources(renamedFile, zOut);
            }

            finalizeZipOutputStream(zOut);

            if (doUpdate) {
                deleteTemporaryFile(renamedFile);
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
        vfss.add(fs);
    }
    vfss.addAll(resources);

    ResourceCollection[] fileSets = new ResourceCollection[vfss.size()];
    vfss.copyInto(fileSets);
    return fileSets;
}

private void prepareZipFile() throws BuildException {
    File parent = zipFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
        throw new BuildException("Failed to create missing parent directory for " + zipFile);
    }
}

private void logAction(String action) {
    if (!skipWriting) {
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

private void addResourcesToZip(ResourceCollection[] fileSets, Resource[][] resourcesToAdd, ZipOutputStream zOut) throws IOException {
    for (int i = 0; i < fileSets.length; i++) {
        if (resourcesToAdd[i].length != 0) {
            addResources(fileSets[i], resourcesToAdd[i], zOut);
        }
    }
}

private void addOldResources(File renamedFile, ZipOutputStream zOut) throws IOException {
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

    for (Object addedFile : addedFiles) {
        PatternSet.NameEntry ne = oldFiles.createExclude();
        ne.setName((String) addedFile);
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

        Resource[] combined = new Resource[resources.length + dirResources.length];
        System.arraycopy(dirResources, 0, combined, 0, dirResources.length);
        System.arraycopy(resources, 0, combined, dirResources.length, resources.length);
        resources = combined;
    }

    return resources;
}

private void deleteTemporaryFile(File renamedFile) {
    if (renamedFile != null && !renamedFile.delete()) {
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