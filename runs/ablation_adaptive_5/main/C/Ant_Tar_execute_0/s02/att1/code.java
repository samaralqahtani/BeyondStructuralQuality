public void execute() throws BuildException {
    validateDestination();

    Vector savedFileSets = (Vector) filesets.clone();
    try {
        addBaseDirectoryFileSet();
        validateResourceCollections();

        if (allResourcesAreUpToDate()) {
            log("Nothing to do: " + tarFile.getAbsolutePath()
                + " is up to date.", Project.MSG_INFO);
            return;
        }

        createParentDirectory();
        buildArchive();
    } finally {
        filesets = savedFileSets;
    }
}

private void validateDestination() {
    if (tarFile == null) {
        throw new BuildException("tarfile attribute must be set!",
                                 getLocation());
    }
    if (tarFile.exists() && tarFile.isDirectory()) {
        throw new BuildException("tarfile is a directory!",
                                 getLocation());
    }
    if (tarFile.exists() && !tarFile.canWrite()) {
        throw new BuildException("Can not write to the specified tarfile!",
                                 getLocation());
    }
}

private void addBaseDirectoryFileSet() {
    if (baseDir == null) {
        return;
    }
    if (!baseDir.exists()) {
        throw new BuildException("basedir does not exist!", getLocation());
    }

    TarFileSet mainFileSet = new TarFileSet(fileset);
    mainFileSet.setDir(baseDir);
    filesets.addElement(mainFileSet);
}

private void validateResourceCollections() {
    if (filesets.size() == 0 && resourceCollections.size() == 0) {
        throw new BuildException(
            "You must supply either a basedir attribute or some nested "
            + "resource collections.",
            getLocation());
    }
}

private boolean allResourcesAreUpToDate() {
    boolean upToDate = true;

    for (Enumeration e = filesets.elements(); e.hasMoreElements();) {
        if (!check((TarFileSet) e.nextElement())) {
            upToDate = false;
        }
    }
    for (Enumeration e = resourceCollections.elements();
         e.hasMoreElements();) {
        if (!check((ResourceCollection) e.nextElement())) {
            upToDate = false;
        }
    }

    return upToDate;
}

private void createParentDirectory() {
    File parent = tarFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
        throw new BuildException(
            "Failed to create missing parent directory for " + tarFile);
    }
}

private void buildArchive() {
    log("Building tar: " + tarFile.getAbsolutePath(), Project.MSG_INFO);

    TarOutputStream output = null;
    try {
        output = createTarOutputStream();
        configureTarOutputStream(output);
        writeResources(output);
    } catch (IOException ioe) {
        throw new BuildException("Problem creating TAR: " + ioe.getMessage(),
                                 ioe, getLocation());
    } finally {
        FileUtils.close(output);
    }
}

private TarOutputStream createTarOutputStream() throws IOException {
    OutputStream fileOutput = new FileOutputStream(tarFile);
    OutputStream bufferedOutput = new BufferedOutputStream(fileOutput);
    return new TarOutputStream(compression.compress(bufferedOutput));
}

private void configureTarOutputStream(TarOutputStream output) {
    output.setDebug(true);

    if (longFileMode.isTruncateMode()) {
        output.setLongFileMode(TarOutputStream.LONGFILE_TRUNCATE);
    } else if (longFileMode.isFailMode() || longFileMode.isOmitMode()) {
        output.setLongFileMode(TarOutputStream.LONGFILE_ERROR);
    } else {
        output.setLongFileMode(TarOutputStream.LONGFILE_GNU);
    }
}

private void writeResources(TarOutputStream output) throws IOException {
    longWarningGiven = false;

    for (Enumeration e = filesets.elements(); e.hasMoreElements();) {
        tar((TarFileSet) e.nextElement(), output);
    }
    for (Enumeration e = resourceCollections.elements();
         e.hasMoreElements();) {
        tar((ResourceCollection) e.nextElement(), output);
    }
}