public void executeMain() throws BuildException {
    checkAttributesAndElements();

    addingNewFiles = true;
    processDoUpdate();
    processGroupFilesets();

    ResourceCollection[] resourceCollections = collectResourceCollections();
    File renamedFile = null;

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

        writeArchive(
            resourceCollections,
            state.getResourcesToAdd(),
            renamedFile
        );
    } catch (IOException ioe) {
        throw handleArchiveCreationFailure(ioe, renamedFile);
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
        collections.addElement(
            (ResourceCollection) resources.elementAt(i)
        );
    }

    ResourceCollection[] result =
        new ResourceCollection[collections.size()];
    collections.copyInto(result);
    return result;
}

private void createParentDirectory() {
    File parent = zipFile.getParentFile();
    if (parent != null
        && !parent.isDirectory()
        && !parent.mkdirs()) {
        throw new BuildException(
            "Failed to create missing parent directory for " + zipFile
        );
    }
}

private void writeArchive(
    ResourceCollection[] resourceCollections,
    Resource[][] resourcesToAdd,
    File renamedFile
) throws IOException {
    logArchiveAction();

    ZipOutputStream output = null;
    boolean success = false;

    try {
        output = createZipOutputStream();
        initZipOutputStream(output);

        addNewResources(resourceCollections, resourcesToAdd, output);

        if (doUpdate) {
            addExistingResources(renamedFile, output);
        }

        if (output != null) {
            output.setComment(comment);
        }

        finalizeZipOutputStream(output);
        deleteTemporaryArchive(renamedFile);
        success = true;
    } finally {
        closeZout(output, success);
    }
}

private void logArchiveAction() {
    if (skipWriting) {
        return;
    }

    String action = doUpdate ? "Updating " : "Building ";
    log(action + archiveType + ": " + zipFile.getAbsolutePath());
}

private ZipOutputStream createZipOutputStream() throws IOException {
    if (skipWriting) {
        return null;
    }

    ZipOutputStream output = new ZipOutputStream(zipFile);
    output.setEncoding(encoding);
    output.setUseLanguageEncodingFlag(useLanguageEncodingFlag);
    output.setCreateUnicodeExtraFields(
        createUnicodeExtraFields.getPolicy()
    );
    output.setFallbackToUTF8(fallBackToUTF8);
    output.setMethod(
        doCompress
            ? ZipOutputStream.DEFLATED
            : ZipOutputStream.STORED
    );
    output.setLevel(level);
    return output;
}

private void addNewResources(
    ResourceCollection[] resourceCollections,
    Resource[][] resourcesToAdd,
    ZipOutputStream output
) throws IOException {
    for (int i = 0; i < resourceCollections.length; i++) {
        if (resourcesToAdd[i].length > 0) {
            addResources(
                resourceCollections[i],
                resourcesToAdd[i],
                output
            );
        }
    }
}

private void addExistingResources(
    File renamedFile,
    ZipOutputStream output
) throws IOException {
    addingNewFiles = false;

    ZipFileSet oldFiles = createOldFileSet(renamedFile);
    DirectoryScanner scanner = oldFiles.getDirectoryScanner(getProject());
    ((ZipScanner) scanner).setEncoding(encoding);

    Resource[] includedResources = getIncludedResources(scanner);
    addResources(oldFiles, includedResources, output);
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
    Resource[] files = getResources(
        scanner,
        scanner.getIncludedFiles()
    );

    if (doFilesonly) {
        return files;
    }

    Resource[] directories = getResources(
        scanner,
        scanner.getIncludedDirectories()
    );

    Resource[] result =
        new Resource[directories.length + files.length];
    System.arraycopy(
        directories,
        0,
        result,
        0,
        directories.length
    );
    System.arraycopy(
        files,
        0,
        result,
        directories.length,
        files.length
    );
    return result;
}

private Resource[] getResources(
    DirectoryScanner scanner,
    String[] names
) {
    Resource[] result = new Resource[names.length];

    for (int i = 0; i < names.length; i++) {
        result[i] = scanner.getResource(names[i]);
    }

    return result;
}

private void deleteTemporaryArchive(File renamedFile) {
    if (!doUpdate || renamedFile == null) {
        return;
    }

    if (!renamedFile.delete()) {
        log(
            "Warning: unable to delete temporary file "
                + renamedFile.getName(),
            Project.MSG_WARN
        );
    }
}

private BuildException handleArchiveCreationFailure(
    IOException cause,
    File renamedFile
) {
    String message =
        "Problem creating " + archiveType + ": " + cause.getMessage();

    if ((!doUpdate || renamedFile != null) && !zipFile.delete()) {
        message +=
            " (and the archive is probably corrupt but I could not delete it)";
    }

    if (doUpdate && renamedFile != null) {
        try {
            FILE_UTILS.rename(renamedFile, zipFile);
        } catch (IOException restoreFailure) {
            message +=
                " (and I couldn't rename the temporary file "
                    + renamedFile.getName()
                    + " back)";
        }
    }

    return new BuildException(message, cause, getLocation());
}