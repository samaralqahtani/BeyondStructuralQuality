public void execute() throws BuildException {
    validateConfiguration();
    
    Vector savedFileSets = (Vector) filesets.clone();
    try {
        prepareFileSets();
        validateFileSets();
        
        if (isUpToDate()) {
            log("Nothing to do: " + tarFile.getAbsolutePath()
                + " is up to date.", Project.MSG_INFO);
            return;
        }
        
        createParentDirectoryIfNeeded();
        buildTarFile();
    } finally {
        filesets = savedFileSets;
    }
}

private void validateConfiguration() throws BuildException {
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

private void prepareFileSets() throws BuildException {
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

private void validateFileSets() throws BuildException {
    if (filesets.size() == 0 && resourceCollections.size() == 0) {
        throw new BuildException("You must supply either a basedir "
                                 + "attribute or some nested resource"
                                 + " collections.",
                                 getLocation());
    }
}

private boolean isUpToDate() throws BuildException {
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

private void createParentDirectoryIfNeeded() throws BuildException {
    File parent = tarFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
        throw new BuildException("Failed to create missing parent"
                                 + " directory for " + tarFile);
    }
}

private void buildTarFile() throws BuildException {
    log("Building tar: " + tarFile.getAbsolutePath(), Project.MSG_INFO);

    TarOutputStream tOut = null;
    try {
        tOut = createTarOutputStream();
        tOut.setDebug(true);
        configureLongFileMode(tOut);

        longWarningGiven = false;
        processFileSets(tOut);
        processResourceCollections(tOut);
    } catch (IOException ioe) {
        String msg = "Problem creating TAR: " + ioe.getMessage();
        throw new BuildException(msg, ioe, getLocation());
    } finally {
        FileUtils.close(tOut);
    }
}

private TarOutputStream createTarOutputStream() throws IOException {
    return new TarOutputStream(
        compression.compress(
            new BufferedOutputStream(
                new FileOutputStream(tarFile))));
}

private void configureLongFileMode(TarOutputStream tOut) {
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

private void processFileSets(TarOutputStream tOut) throws IOException {
    for (Enumeration e = filesets.elements();
         e.hasMoreElements();) {
        tar((TarFileSet) e.nextElement(), tOut);
    }
}

private void processResourceCollections(TarOutputStream tOut) throws IOException {
    for (Enumeration e = resourceCollections.elements();
         e.hasMoreElements();) {
        tar((ResourceCollection) e.nextElement(), tOut);
    }
}