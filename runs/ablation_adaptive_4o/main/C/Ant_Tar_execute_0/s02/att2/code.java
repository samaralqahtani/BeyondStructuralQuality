public void execute() throws BuildException {
    validateTarFile();
    Vector savedFileSets = (Vector) filesets.clone();

    try {
        prepareFileSets();
        validateResources();

        if (isUpToDate()) {
            log("Nothing to do: " + tarFile.getAbsolutePath() + " is up to date.", Project.MSG_INFO);
            return;
        }

        createParentDirectory();
        log("Building tar: " + tarFile.getAbsolutePath(), Project.MSG_INFO);

        TarOutputStream tOut = null;
        try {
            tOut = createTarOutputStream();
            processFileSets(tOut);
            processResourceCollections(tOut);
        } catch (IOException ioe) {
            throw new BuildException("Problem creating TAR: " + ioe.getMessage(), ioe, getLocation());
        } finally {
            if (tOut != null) {
                try {
                    tOut.close();
                } catch (IOException e) {
                    // Log and suppress the exception during close
                    log("Error closing TarOutputStream: " + e.getMessage(), Project.MSG_WARN);
                }
            }
        }
    } finally {
        filesets = savedFileSets;
    }
}

private void validateTarFile() throws BuildException {
    if (tarFile == null) {
        throw new BuildException("tarfile attribute must be set!", getLocation());
    }

    if (tarFile.exists()) {
        if (tarFile.isDirectory()) {
            throw new BuildException("tarfile is a directory!", getLocation());
        }
        if (!tarFile.canWrite()) {
            throw new BuildException("Cannot write to the specified tarfile!", getLocation());
        }
    }
}

private void prepareFileSets() throws BuildException {
    if (baseDir != null) {
        if (!baseDir.exists()) {
            throw new BuildException("basedir does not exist!", getLocation());
        }

        TarFileSet mainFileSet = new TarFileSet(fileset);
        mainFileSet.setDir(baseDir);
        filesets.addElement(mainFileSet);
    }
}

private void validateResources() throws BuildException {
    if (filesets.isEmpty() && resourceCollections.isEmpty()) {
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

private void createParentDirectory() throws BuildException {
    File parent = tarFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
        throw new BuildException("Failed to create missing parent directory for " + tarFile);
    }
}

private TarOutputStream createTarOutputStream() throws IOException {
    TarOutputStream tOut = new TarOutputStream(
        compression.compress(new BufferedOutputStream(new FileOutputStream(tarFile))));
    tOut.setDebug(true);
    configureLongFileMode(tOut);
    return tOut;
}

private void configureLongFileMode(TarOutputStream tOut) {
    if (longFileMode.isTruncateMode()) {
        tOut.setLongFileMode(TarOutputStream.LONGFILE_TRUNCATE);
    } else if (longFileMode.isFailMode() || longFileMode.isOmitMode()) {
        tOut.setLongFileMode(TarOutputStream.LONGFILE_ERROR);
    } else {
        tOut.setLongFileMode(TarOutputStream.LONGFILE_GNU);
    }
}

private void processFileSets(TarOutputStream tOut) throws IOException {
    longWarningGiven = false;
    for (Enumeration e = filesets.elements(); e.hasMoreElements();) {
        tar((TarFileSet) e.nextElement(), tOut);
    }
}

private void processResourceCollections(TarOutputStream tOut) throws IOException {
    for (Enumeration e = resourceCollections.elements(); e.hasMoreElements();) {
        tar((ResourceCollection) e.nextElement(), tOut);
    }
}