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