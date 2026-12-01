public void executeMain() throws BuildException {
    checkAttributesAndElements();

    File renamedFile = null;
    addingNewFiles = true;

    processDoUpdate();
    processGroupFilesets();

    ResourceCollection[] resourceCollections = collectResourceCollections();

    try {
        ArchiveState state =
            getResourcesToAdd(resourceCollections, zipFile, false);

        if (!state.isOutOfDate()) {
            return;
        }

        createParentDirectory();
        updatedFile = true;

        if (!zipFile.exists() && state.isWithoutAnyResources()) {
            createEmptyZip(zipFile);
            return;
        }

        if (doUpdate) {
            renamedFile = renameFile();
        }

        logArchiveOperation();
        writeArchive(resourceCollections, state.getResourcesToAdd(),
                     renamedFile);
    } catch (IOException ioe) {
        throw createArchiveException(ioe, renamedFile);
    } finally {
        cleanUp();
    }
}

private ResourceCollection[] collectResourceCollections() {
    Vector collections = new Vector();

    if (baseDir != null) {
        FileSet implicitFileSet = (FileSet) getImplicitFileSet().clone();
        implicitFileSet.setDir(baseDir);
        collections.addElement(implicitFileSet);
    }

    for (int i = 0; i < resources.size(); i++) {
        collections.addElement(resources.elementAt(i));
    }

    ResourceCollection[] result =
        new ResourceCollection[collections.size()];
    collections.copyInto(result);
    return result;
}

private void createParentDirectory() {
    File parent = zipFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
        throw new BuildException("Failed to create missing parent"
                                 + " directory for " + zipFile);
    }
}

private void logArchiveOperation() {
    if (!skipWriting) {
        String action = doUpdate ? "Updating " : "Building ";
        log(action + archiveType + ": " + zipFile.getAbsolutePath());
    }
}

private void writeArchive(ResourceCollection[] collections,
                          Resource[][] resourcesToAdd,
                          File renamedFile) throws IOException {
    ZipOutputStream zOut = null;
    boolean success = false;

    try {
        zOut = createZipOutputStream();
        initZipOutputStream(zOut);

        addNewResources(collections, resourcesToAdd, zOut);

        if (doUpdate) {
            addExistingResources(renamedFile, zOut);
        }

        if (zOut != null) {
            zOut.setComment(comment);
        }

        finalizeZipOutputStream(zOut);
        deleteTemporaryArchive(renamedFile);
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
    zOut.setMethod(doCompress
                   ? ZipOutputStream.DEFLATED
                   : ZipOutputStream.STORED);
    zOut.setLevel(level);
    return zOut;
}

private void addNewResources(ResourceCollection[] collections,
                             Resource[][] resourcesToAdd,
                             ZipOutputStream zOut) throws IOException {
    for (int i = 0; i < collections.length; i++) {
        if (resourcesToAdd[i].length > 0) {
            addResources(collections[i], resourcesToAdd[i], zOut);
        }
    }
}

private void addExistingResources(File renamedFile,
                                  ZipOutputStream zOut) throws IOException {
    addingNewFiles = false;

    ZipFileSet oldFiles = createOldFileSet(renamedFile);
    DirectoryScanner scanner = oldFiles.getDirectoryScanner(getProject());
    ((ZipScanner) scanner).setEncoding(encoding);

    Resource[] oldResources = getIncludedResources(scanner);
    addResources(oldFiles, oldResources, zOut);
}

private ZipFileSet createOldFileSet(File renamedFile) {
    ZipFileSet oldFiles = new ZipFileSet();
    oldFiles.setProject(getProject());
    oldFiles.setSrc(renamedFile);
    oldFiles.setDefaultexcludes(false);

    for (int i = 0; i < addedFiles.size(); i++) {
        PatternSet.NameEntry exclude = oldFiles.createExclude();
        exclude.setName((String) addedFiles.elementAt(i));
    }

    return oldFiles;
}

private Resource[] getIncludedResources(DirectoryScanner scanner) {
    Resource[] files =
        getScannerResources(scanner, scanner.getIncludedFiles());

    if (doFilesonly) {
        return files;
    }

    Resource[] directories =
        getScannerResources(scanner, scanner.getIncludedDirectories());
    Resource[] result =
        new Resource[directories.length + files.length];

    System.arraycopy(directories, 0, result, 0, directories.length);
    System.arraycopy(files, 0, result, directories.length, files.length);
    return result;
}

private Resource[] getScannerResources(DirectoryScanner scanner,
                                       String[] names) {
    Resource[] result = new Resource[names.length];

    for (int i = 0; i < names.length; i++) {
        result[i] = scanner.getResource(names[i]);
    }

    return result;
}

private void deleteTemporaryArchive(File renamedFile) {
    if (doUpdate && !renamedFile.delete()) {
        log("Warning: unable to delete temporary file "
            + renamedFile.getName(), Project.MSG_WARN);
    }
}

private BuildException createArchiveException(IOException cause,
                                              File renamedFile) {
    String message = "Problem creating " + archiveType + ": "
        + cause.getMessage();

    if ((!doUpdate || renamedFile != null) && !zipFile.delete()) {
        message += " (and the archive is probably corrupt but I could not "
            + "delete it)";
    }

    if (doUpdate && renamedFile != null) {
        try {
            FILE_UTILS.rename(renamedFile, zipFile);
        } catch (IOException restoreFailure) {
            message += " (and I couldn't rename the temporary file "
                + renamedFile.getName() + " back)";
        }
    }

    return new BuildException(message, cause, getLocation());
}