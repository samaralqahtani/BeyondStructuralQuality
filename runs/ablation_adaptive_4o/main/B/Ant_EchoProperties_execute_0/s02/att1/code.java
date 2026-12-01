public void execute() throws BuildException {
    validateInput();

    Hashtable allProps = loadProperties();

    addPropertySets(allProps);

    writeProperties(allProps);
}

private void validateInput() throws BuildException {
    if (prefix != null && regex != null) {
        throw new BuildException("Please specify either prefix or regex, but not both", getLocation());
    }

    if (inFile != null) {
        validateFile(inFile, "srcfile");
    }
}

private void validateFile(File file, String fileType) throws BuildException {
    if (file.exists() && file.isDirectory()) {
        handleFileError(fileType + " is a directory!");
    } else if (file.exists() && !file.canRead()) {
        handleFileError("Cannot read from the specified " + fileType + "!");
    }
}

private void handleFileError(String message) throws BuildException {
    if (failonerror) {
        throw new BuildException(message, getLocation());
    } else {
        log(message, Project.MSG_ERR);
    }
}

private Hashtable loadProperties() throws BuildException {
    Hashtable allProps = new Hashtable();

    if (inFile == null && propertySets.isEmpty()) {
        allProps.putAll(getProject().getProperties());
    } else if (inFile != null) {
        loadPropertiesFromFile(allProps);
    }

    return allProps;
}

private void loadPropertiesFromFile(Hashtable allProps) throws BuildException {
    FileInputStream in = null;
    try {
        in = new FileInputStream(inFile);
        Properties props = new Properties();
        props.load(in);
        allProps.putAll(props);
    } catch (FileNotFoundException fnfe) {
        handleFileException("Could not find file " + inFile.getAbsolutePath(), fnfe);
    } catch (IOException ioe) {
        handleFileException("Could not read file " + inFile.getAbsolutePath(), ioe);
    } finally {
        FileUtils.close(in);
    }
}

private void handleFileException(String message, Exception e) throws BuildException {
    if (failonerror) {
        throw new BuildException(message, e, getLocation());
    } else {
        log(message, Project.MSG_WARN);
    }
}

private void addPropertySets(Hashtable allProps) {
    Enumeration e = propertySets.elements();
    while (e.hasMoreElements()) {
        PropertySet ps = (PropertySet) e.nextElement();
        allProps.putAll(ps.getProperties());
    }
}

private void writeProperties(Hashtable allProps) throws BuildException {
    OutputStream os = null;
    try {
        if (destfile == null) {
            os = new ByteArrayOutputStream();
            saveProperties(allProps, os);
            log(os.toString(), Project.MSG_INFO);
        } else {
            validateFileForWriting(destfile, "destfile");
            os = new FileOutputStream(destfile);
            saveProperties(allProps, os);
        }
    } catch (IOException ioe) {
        handleWriteException(ioe);
    } finally {
        closeOutputStream(os);
    }
}

private void validateFileForWriting(File file, String fileType) throws BuildException {
    if (file.exists() && file.isDirectory()) {
        handleFileError(fileType + " is a directory!");
    } else if (file.exists() && !file.canWrite()) {
        handleFileError("Cannot write to the specified " + fileType + "!");
    }
}

private void handleWriteException(IOException ioe) throws BuildException {
    if (failonerror) {
        throw new BuildException(ioe, getLocation());
    } else {
        log(ioe.getMessage(), Project.MSG_INFO);
    }
}

private void closeOutputStream(OutputStream os) {
    if (os != null) {
        try {
            os.close();
        } catch (IOException ex) {
            // Ignore
        }
    }
}