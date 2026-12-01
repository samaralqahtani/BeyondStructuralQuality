public void execute() throws BuildException {
    validateTarFile();
    Vector savedFileSets = cloneFileSets();
    try {
        addMainFileSet();
        validateFileSetsAndResourceCollections();
        if (isUpToDate()) {
            logUpToDate();
            return;
        }
        createParentDirectory();
        logBuildingTar();
        createTar();
    } finally {
        restoreFileSets(savedFileSets);
    }
}

private void validateTarFile() throws BuildException {
    if (tarFile == null) {
        throw new BuildException("tarfile attribute must be set!", getLocation());
    }
    if (tarFile.exists() && tarFile.isDirectory()) {
        throw new BuildException("tarfile is a directory!", getLocation());
    }
    if (tarFile.exists() && !tarFile.canWrite()) {
        throw new BuildException("Can not write to the specified tarfile!", getLocation());
    }
}

private Vector cloneFileSets() {
    return (Vector) filesets.clone();
}

private void addMainFileSet() throws BuildException {
    if (baseDir != null) {
        if (!baseDir.exists()) {
            throw new BuildException("basedir does not exist!", getLocation());
        }
        TarFileSet mainFileSet = new TarFileSet(fileset);
        mainFileSet.setDir(baseDir);
        filesets.addElement(mainFileSet);
    }
}

private void validateFileSetsAndResourceCollections() throws BuildException {
    if (filesets.size() == 0 && resourceCollections.size() == 0) {
        throw new BuildException("You must supply either a basedir attribute or some nested resource collections.", getLocation());
    }
}

private boolean isUpToDate() {
    boolean upToDate = true;
    for (Enumeration e = filesets.elements(); e.hasMoreElements();) {
        upToDate &= check((TarFileSet) e.nextElement());
    }
    for (Enumeration e = resourceCollections.elements(); e.hasMoreElements();) {
        upToDate &= check((ResourceCollection) e.nextElement());
    }
    return upToDate;
}

private void logUpToDate() {
    log("Nothing to do: " + tarFile.getAbsolutePath() + " is up to date.", Project.MSG_INFO);
}

private void createParentDirectory() throws BuildException {
    File parent = tarFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
        throw new BuildException("Failed to create missing parent directory for " + tarFile);
    }
}

private void logBuildingTar() {
    log("Building tar: " + tarFile.getAbsolutePath(), Project.MSG_INFO);
}

private void createTar() throws BuildException {
    TarOutputStream tOut = null;
    try {
        tOut = new TarOutputStream(compression.compress(new BufferedOutputStream(new FileOutputStream(tarFile))));
        setTarOutputStreamMode(tOut);
        longWarningGiven = false;
        tarFileSets(tOut);
        tarResourceCollections(tOut);
    } catch (IOException ioe) {
        String msg = "Problem creating TAR: " + ioe.getMessage();
        throw new BuildException(msg, ioe, getLocation());
    } finally {
        FileUtils.close(tOut);
    }
}

private void setTarOutputStreamMode(TarOutputStream tOut) {
    if (longFileMode.isTruncateMode()) {
        tOut.setLongFileMode(TarOutputStream.LONGFILE_TRUNCATE);
    } else if (longFileMode.isFailMode() || longFileMode.isOmitMode()) {
        tOut.setLongFileMode(TarOutputStream.LONGFILE_ERROR);
    } else {
        tOut.setLongFileMode(TarOutputStream.LONGFILE_GNU);
    }
}

private void tarFileSets(TarOutputStream tOut) throws IOException {
    for (Enumeration e = filesets.elements(); e.hasMoreElements();) {
        tar((TarFileSet) e.nextElement(), tOut);
    }
}

private void tarResourceCollections(TarOutputStream tOut) throws IOException {
    for (Enumeration e = resourceCollections.elements(); e.hasMoreElements();) {
        tar((ResourceCollection) e.nextElement(), tOut);
    }
}

private void restoreFileSets(Vector savedFileSets) {
    filesets = savedFileSets;
}