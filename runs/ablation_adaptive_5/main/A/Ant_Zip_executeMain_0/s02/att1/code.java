public void executeMain() throws BuildException {
    checkAttributesAndElements();

    File renamedFile = null;
    addingNewFiles = true;

    try {
        processDoUpdate();
        processGroupFilesets();

        ResourceCollection[] resourceCollections = collectResourceCollections();
        ArchiveState state = getResourcesToAdd(resourceCollections, zipFile, false);

        if (!state.isOutOfDate()) {
            return;
        }

        ensureParentDirectoryExists();
        updatedFile = true;

        if (createEmptyArchiveIfNecessary(state)) {
            return;
        }

        if (doUpdate) {
            renamedFile = renameFile();
        }

        logArchiveAction();
        writeArchive(resourceCollections, state.getResourcesToAdd(), renamedFile);
    } catch (IOException ioe) {
        handleArchiveCreationFailure(ioe, renamedFile);
    } finally {
        cleanUp();
    }
}

private ResourceCollection[] collectResourceCollections() {
    Vector collected = new Vector();

    if (baseDir != null) {
        FileSet implicitFileSet = (FileSet) getImplicitFileSet().clone();
        implicitFileSet.setDir(baseDir);
        collected.addElement(implicitFileSet);
    }

    final int resourceCount = resources.size();
    for (int i = 0; i < resourceCount; i++) {
        collected.addElement(resources.elementAt(i));
    }

    ResourceCollection[] result =
        new ResourceCollection[collected.size()];
    collected.copyInto(result);
    return result;
}

private void ensureParentDirectoryExists() {
    File parent = zipFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
        throw new BuildException(
            "Failed to create missing parent directory for " + zipFile);
    }
}

private boolean createEmptyArchiveIfNecessary(ArchiveState state)
    throws IOException {

    if (zipFile.exists() || !state.isWithoutAnyResources()) {
        return false;
    }

    createEmptyZip(zipFile);
    return true;
}

private void logArchiveAction() {
    if (skipWriting) {
        return;
    }

    String action = doUpdate ? "Updating " : "Building ";
    log(action + archiveType + ": " + zipFile.getAbsolutePath());
}

private void writeArchive(ResourceCollection[] resourceCollections,
                          Resource[][] resourcesToAdd,
                          File renamedFile) throws IOException {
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

private ZipOutputStream createZipOutputStream() throws IOException {
    if (skipWriting) {
        return null;
    }

    ZipOutputStream output = new ZipOutputStream(zipFile);
    output.setEncoding(encoding);
    output.setUseLanguageEncodingFlag(useLanguageEncodingFlag);
    output.setCreateUnicodeExtraFields(createUnicodeExtraFields.getPolicy());
    output.setFallbackToUTF8(fallBackToUTF8);
    output.setMethod(doCompress
        ? ZipOutputStream.DEFLATED
        : ZipOutputStream.STORED);
    output.setLevel(level);
    return output;
}

private void addNewResources(ResourceCollection[] resourceCollections,
                             Resource[][] resourcesToAdd,
                             ZipOutputStream output) throws IOException {
    for (int i = 0; i < resourceCollections.length; i++) {
        if (resourcesToAdd[i].length > 0) {
            addResources(resourceCollections[i], resourcesToAdd[i], output);
        }
    }
}

private void addExistingResources(File renamedFile, ZipOutputStream output)
    throws IOException {

    addingNewFiles = false;

    ZipFileSet oldFiles = createOldFilesSet(renamedFile);
    DirectoryScanner scanner = oldFiles.getDirectoryScanner(getProject());
    ((ZipScanner) scanner).setEncoding(encoding);

    Resource[] oldResources = collectOldResources(scanner);
    addResources(oldFiles, oldResources, output);
}

private ZipFileSet createOldFilesSet(File renamedFile) {
    ZipFileSet oldFiles = new ZipFileSet();
    oldFiles.setProject(getProject());
    oldFiles.setSrc(renamedFile);
    oldFiles.setDefaultexcludes(false);

    final int addedFileCount = addedFiles.size();
    for (int i = 0; i < addedFileCount; i++) {
        PatternSet.NameEntry exclude = oldFiles.createExclude();
        exclude.setName((String) addedFiles.elementAt(i));
    }

    return oldFiles;
}

private Resource[] collectOldResources(DirectoryScanner scanner) {
    Resource[] files = toResources(scanner, scanner.getIncludedFiles());

    if (doFilesonly) {
        return files;
    }

    Resource[] directories =
        toResources(scanner, scanner.getIncludedDirectories());
    return combine(directories, files);
}

private Resource[] toResources(DirectoryScanner scanner, String[] names) {
    Resource[] result = new Resource[names.length];

    for (int i = 0; i < names.length; i++) {
        result[i] = scanner.getResource(names[i]);
    }

    return result;
}

private Resource[] combine(Resource[] first, Resource[] second) {
    Resource[] result = new Resource[first.length + second.length];
    System.arraycopy(first, 0, result, 0, first.length);
    System.arraycopy(second, 0, result, first.length, second.length);
    return result;
}

private void deleteTemporaryArchive(File renamedFile) {
    if (!doUpdate || renamedFile == null) {
        return;
    }

    if (!renamedFile.delete()) {
        log("Warning: unable to delete temporary file "
            + renamedFile.getName(), Project.MSG_WARN);
    }
}

private void handleArchiveCreationFailure(IOException cause, File renamedFile)
    throws BuildException {

    String message = "Problem creating " + archiveType + ": "
        + cause.getMessage();

    if (shouldDeleteFailedArchive(renamedFile) && !zipFile.delete()) {
        message += " (and the archive is probably corrupt but I could not "
            + "delete it)";
    }

    if (doUpdate && renamedFile != null) {
        message = restoreOriginalArchive(renamedFile, message);
    }

    throw new BuildException(message, cause, getLocation());
}

private boolean shouldDeleteFailedArchive(File renamedFile) {
    return !doUpdate || renamedFile != null;
}

private String restoreOriginalArchive(File renamedFile, String message) {
    try {
        FILE_UTILS.rename(renamedFile, zipFile);
    } catch (IOException restoreFailure) {
        message += " (and I couldn't rename the temporary file "
            + renamedFile.getName() + " back)";
    }

    return message;
}