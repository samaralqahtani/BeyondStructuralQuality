public void execute() throws BuildException {
    validateTarFile();

    Vector savedFileSets = (Vector) filesets.clone();
    try {
        addBaseDirectoryFileSet();
        validateResources();

        if (isUpToDate()) {
            log("Nothing to do: " + tarFile.getAbsolutePath()
                    + " is up to date.", Project.MSG_INFO);
            return;
        }

        createParentDirectory();
        buildTar();
    } finally {
        filesets = savedFileSets;
    }
}

private void validateTarFile() {
    if (tarFile == null) {
        throw new BuildException("tarfile attribute must be set!",
                getLocation());
    }
    if (tarFile.isDirectory()) {
        throw new BuildException("tarfile is a directory!",
                getLocation());
    }
    if (tarFile.exists() && !tarFile.canWrite()) {
        throw new BuildException(
                "Can not write to the specified tarfile!", getLocation());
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

private void validateResources() {
    if (filesets.isEmpty() && resourceCollections.isEmpty()) {
        throw new BuildException(
                "You must supply either a basedir attribute or some nested "
                        + "resource collections.",
                getLocation());
    }
}

private boolean isUpToDate() {
    boolean upToDate = true;

    for (Enumeration e = filesets.elements(); e.hasMoreElements();) {
        upToDate &= check((TarFileSet) e.nextElement());
    }
    for (Enumeration e = resourceCollections.elements();
            e.hasMoreElements();) {
        upToDate &= check((ResourceCollection) e.nextElement());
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

private void buildTar() {
    log("Building tar: " + tarFile.getAbsolutePath(), Project.MSG_INFO);

    TarOutputStream output = null;
    try {
        output = createTarOutputStream();
        configureLongFileMode(output);
        writeTarContents(output);
    } catch (IOException exception) {
        throw new BuildException(
                "Problem creating TAR: " + exception.getMessage(),
                exception,
                getLocation());
    } finally {
        FileUtils.close(output);
    }
}

private TarOutputStream createTarOutputStream() throws IOException {
    TarOutputStream output = new TarOutputStream(
            compression.compress(
                    new BufferedOutputStream(
                            new FileOutputStream(tarFile))));
    output.setDebug(true);
    return output;
}

private void configureLongFileMode(TarOutputStream output) {
    if (longFileMode.isTruncateMode()) {
        output.setLongFileMode(TarOutputStream.LONGFILE_TRUNCATE);
        return;
    }
    if (longFileMode.isFailMode() || longFileMode.isOmitMode()) {
        output.setLongFileMode(TarOutputStream.LONGFILE_ERROR);
        return;
    }
    output.setLongFileMode(TarOutputStream.LONGFILE_GNU);
}

private void writeTarContents(TarOutputStream output) throws IOException {
    longWarningGiven = false;

    for (Enumeration e = filesets.elements(); e.hasMoreElements();) {
        tar((TarFileSet) e.nextElement(), output);
    }
    for (Enumeration e = resourceCollections.elements();
            e.hasMoreElements();) {
        tar((ResourceCollection) e.nextElement(), output);
    }
}