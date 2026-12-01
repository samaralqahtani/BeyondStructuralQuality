public void executeMain() throws BuildException {
    checkAttributesAndElements();

    addingNewFiles = true;

    processDoUpdate();
    processGroupFilesets();

    List<ResourceCollection> resourceCollections = collectResourceCollections();

    boolean success = false;
    try {
        ArchiveState state = getResourcesToAdd(resourceCollections.toArray(new ResourceCollection[0]), zipFile, false);

        if (!state.isOutOfDate()) {
            return;
        }

        createParentDirectoryIfNotExists();

        updatedFile = true;
        if (!zipFile.exists() && state.isWithoutAnyResources()) {
            createEmptyZip(zipFile);
            return;
        }

        Resource[][] resourcesToAdd = state.getResourcesToAdd();

        File renamedFile = null;
        if (doUpdate) {
            renamedFile = renameFile();
        }

        logAction();

        try (ZipOutputStream zOut = initializeZipOutputStream()) {
            addResourcesToArchive(resourceCollections, resourcesToAdd, zOut);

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

            success = true;
        } catch (IOException ioe) {
            handleIOException(ioe, renamedFile);
        }
    } finally {
        cleanUp();
    }
}

private List<ResourceCollection> collectResourceCollections() {
    List<ResourceCollection> resourceCollections = new ArrayList<>();
    if (baseDir != null) {
        FileSet fs = (FileSet) getImplicitFileSet().clone();
        fs.setDir(baseDir);
        resourceCollections.add(fs);
    }
    resourceCollections.addAll(resources);
    return resourceCollections;
}

private void createParentDirectoryIfNotExists() throws BuildException {
    File parent = zipFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
        throw new BuildException("Failed to create missing parent directory for " + zipFile);
    }
}

private void logAction() {
    String action = doUpdate ? "Updating " : "Building ";
    if (!skipWriting) {
        log(action + archiveType + ": " + zipFile.getAbsolutePath());
    }
}

private ZipOutputStream initializeZipOutputStream() throws FileNotFoundException {
    ZipOutputStream zOut = null;
    if (!skipWriting) {
        zOut = new ZipOutputStream(new FileOutputStream(zipFile));
        zOut.setEncoding(encoding);
        zOut.setUseLanguageEncodingFlag(useLanguageEncodingFlag);
        zOut.setCreateUnicodeExtraFields(createUnicodeExtraFields.getPolicy());
        zOut.setFallbackToUTF8(fallBackToUTF8);
        zOut.setMethod(doCompress ? ZipOutputStream.DEFLATED : ZipOutputStream.STORED);
        zOut.setLevel(level);
    }
    initZipOutputStream(zOut);
    return zOut;
}

private void addResourcesToArchive(List<ResourceCollection> resourceCollections, Resource[][] resourcesToAdd, ZipOutputStream zOut) throws IOException {
    for (int i = 0; i < resourceCollections.size(); i++) {
        if (resourcesToAdd[i].length != 0) {
            addResources(resourceCollections.get(i), resourcesToAdd[i], zOut);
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

    Resource[] resources = getIncludedResources(ds);

    addResources(oldFiles, resources, zOut);
}

private Resource[] getIncludedResources(DirectoryScanner ds) {
    String[] files = ds.getIncludedFiles();
    Resource[] resources = new Resource[files.length];
    for (int i = 0; i < files.length; i++) {
        resources[i] = ds.getResource(files[i]);
    }

    if (!doFilesonly) {
        String[] directories = ds.getIncludedDirectories();
        Resource[] dirResources = new Resource[directories.length];
        for (int i = 0; i < directories.length; i++) {
            dirResources[i] = ds.getResource(directories[i]);
        }
        resources = Stream.concat(Arrays.stream(dirResources), Arrays.stream(resources)).toArray(Resource[]::new);
    }
    return resources;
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