public void executeMain() throws BuildException {
    checkAttributesAndElements();
    File renamedFile = null;
    addingNewFiles = true;

    processDoUpdate();
    processGroupFilesets();

    Vector vfss = collectFilesets();

    try {
        ArchiveState state = getResourcesToAdd((ResourceCollection[]) vfss.toArray(new ResourceCollection[vfss.size()]), zipFile, false);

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

            addResourcesToArchive(vfss, addThem, zOut);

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

private Vector collectFilesets() {
    Vector vfss = new Vector();
    if (baseDir != null) {
        FileSet fs = (FileSet) getImplicitFileSet().clone();
        fs.setDir(baseDir);
        vfss.addElement(fs);
    }
    vfss.addAll(resources);
    return vfss;
}

// ... rest of the methods remain the same