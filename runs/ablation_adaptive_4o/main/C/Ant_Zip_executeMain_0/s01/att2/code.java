public void executeMain() throws BuildException {
    checkAttributesAndElements();

    File renamedFile = null;
    addingNewFiles = true;

    processDoUpdate();
    processGroupFilesets();

    Vector vfss = collectFileSets();
    ResourceCollection[] fss = convertVectorToArray(vfss);

    boolean success = false;
    ZipOutputStream zOut = null;

    try {
        ArchiveState state = getResourcesToAdd(fss, zipFile, false);

        if (!state.isOutOfDate()) {
            return;
        }

        prepareZipFile();

        if (!zipFile.exists() && state.isWithoutAnyResources()) {
            createEmptyZip(zipFile);
            return;
        }

        Resource[][] addThem = state.getResourcesToAdd();

        if (doUpdate) {
            renamedFile = renameFile();
        }

        logAction(doUpdate ? "Updating " : "Building ");

        if (!skipWriting) {
            zOut = initializeZipOutputStream();
            initZipOutputStream(zOut);

            addResourcesToArchive(fss, addThem, zOut);

            if (doUpdate) {
                addOldResources(renamedFile, zOut);
            }

            if (zOut != null) {
                zOut.setComment(comment);
            }

            finalizeZipOutputStream(zOut);

            if (doUpdate) {
                deleteTemporaryFile(renamedFile);
            }
        }

        success = true;
    } catch (IOException ioe) {
        handleIOException(ioe, renamedFile);
    } finally {
        closeZipOutputStream(zOut, success);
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

private ResourceCollection[] convertVectorToArray(Vector vfss) {
    ResourceCollection[] fss = new ResourceCollection[vfss.size()];
    vfss.copyInto(fss);
    return fss;
}

private void prepareZipFile() throws BuildException {
    File parent = zipFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
        throw new BuildException("Failed to create missing parent directory for " + zipFile);
    }
    updatedFile = true;
}

private void logAction(String action) {
    if (!skipWriting) {
        log(action + archiveType + ": " + zipFile.getAbsolutePath());
    }
}

private ZipOutputStream initializeZipOutputStream() throws IOException {
    ZipOutputStream zOut = new ZipOutputStream(zipFile);
    zOut.setEncoding(encoding);
    zOut.setUseLanguageEncodingFlag(useLanguageEncodingFlag);
    zOut.setCreateUnicodeExtraFields(createUnicodeExtraFields.getPolicy());
    zOut.setFallbackToUTF8(fallBackToUTF8);
    zOut.setMethod(doCompress ? ZipOutputStream.DEFLATED : ZipOutputStream.STORED);
    zOut.setLevel(level);
    return zOut;
}

private void addResourcesToArchive(ResourceCollection[] fss, Resource[][] addThem, ZipOutputStream zOut) throws IOException {
    for (int i = 0; i < fss.length; i++) {
        if (addThem[i].length != 0) {
            addResources(fss[i], addThem[i], zOut);
        }
    }
}

private void addOldResources(File renamedFile, ZipOutputStream zOut) throws IOException {
    addingNewFiles = false;
    ZipFileSet oldFiles = createOldFileSet(renamedFile);

    DirectoryScanner ds = oldFiles.getDirectoryScanner(getProject());
    ((ZipScanner) ds).setEncoding(encoding);

    Resource[] resources = collectResources(ds);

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

private Resource[] collectResources(DirectoryScanner ds) {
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

private void closeZipOutputStream(ZipOutputStream zOut, boolean success) {
    if (zOut != null) {
        try {
            closeZout(zOut, success);
        } catch (IOException e) {
            log("Error closing ZipOutputStream: " + e.getMessage(), Project.MSG_ERR);
        }
    }
}