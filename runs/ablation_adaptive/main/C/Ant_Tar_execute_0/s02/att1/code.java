public void execute() throws BuildException {
    validateTarFile();

    Vector savedFileSets = (Vector) filesets.clone();
    try {
        addMainFileSetToProcess();

        validateFileSetsAndResourceCollections();

        if (isUpToDate()) {
            log("Nothing to do: " + tarFile.getAbsolutePath()
                    + " is up to date.", Project.MSG_INFO);
            return;
        }

        createParentDirectory();

        log("Building tar: " + tarFile.getAbsolutePath(), Project.MSG_INFO);

        createTar();
    } finally {
        filesets = savedFileSets;
    }
}

private void validateTarFile() throws BuildException {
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

private void addMainFileSetToProcess() throws BuildException {
    if (baseDir != null) {
        if (!baseDir.exists()) {
            throw new BuildException("basedir does not exist!",
                    getLocation());
        }

        // add the main fileset to the list of filesets to process.
        TarFileSet mainFileSet = new TarFileSet(fileset);
        mainFileSet.setDir(baseDir);
        filesets.addElement(mainFileSet);
    }
}

private void validateFileSetsAndResourceCollections() throws BuildException {
    if (filesets.size() == 0 && resourceCollections.size() == 0) {
        throw new BuildException("You must supply either a basedir "
                + "attribute or some nested resource"
                + " collections.",
                getLocation());
    }
}

private boolean isUpToDate() {
    // check if tar is out of date with respect to each
    // fileset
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

private void createParentDirectory() throws BuildException {
    File parent = tarFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
        throw new BuildException("Failed to create missing parent"
                + " directory for " + tarFile);
    }
}

private void createTar() throws BuildException {
    TarOutputStream tOut = null;
    try {
        tOut = new TarOutputStream(
                compression.compress(
                        new BufferedOutputStream(
                                new FileOutputStream(tarFile))));
        tOut.setDebug(true);
        setLongFileMode(tOut);

        longWarningGiven = false;
        for (Enumeration e = filesets.elements();
             e.hasMoreElements();) {
            tar((TarFileSet) e.nextElement(), tOut);
        }
        for (Enumeration e = resourceCollections.elements();
             e.hasMoreElements();) {
            tar((ResourceCollection) e.nextElement(), tOut);
        }
    } catch (IOException ioe) {
        String msg = "Problem creating TAR: " + ioe.getMessage();
        throw new BuildException(msg, ioe, getLocation());
    } finally {
        FileUtils.close(tOut);
    }
}

private void setLongFileMode(TarOutputStream tOut) {
    if (longFileMode.isTruncateMode()) {
        tOut.setLongFileMode(TarOutputStream.LONGFILE_TRUNCATE);
    } else if (longFileMode.isFailMode()
            || longFileMode.isOmitMode()) {
        tOut.setLongFileMode(TarOutputStream.LONGFILE_ERROR);
    } else {
        // warn or GNU
        tOut.setLongFileMode(TarOutputStream.LONGFILE_GNU);
    }
}