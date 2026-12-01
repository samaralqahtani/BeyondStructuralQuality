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
}

private Hashtable loadProperties() throws BuildException {
    Hashtable allProps = new Hashtable();

    if (inFile == null && propertySets.isEmpty()) {
        allProps.putAll(getProject().getProperties());
    } else if (inFile != null) {
        validateInputFile();
        loadPropertiesFromFile(allProps);
    }

    return allProps;
}

private void validateInputFile() throws BuildException {
    if (inFile.exists() && inFile.isDirectory()) {
        handleError("srcfile is a directory!");
    }

    if (inFile.exists() && !inFile.canRead()) {
        handleError("Cannot read from the specified srcfile!");
    }
}

private void loadPropertiesFromFile(Hashtable allProps) throws BuildException {
    FileInputStream in = null;
    try {
        in = new FileInputStream(inFile);
        Properties props = new Properties();
        props.load(in);
        allProps.putAll(props);
    } catch (FileNotFoundException fnfe) {
        handleFileError("Could not find file " + inFile.getAbsolutePath(), fnfe);
    } catch (IOException ioe) {
        handleFileError("Could not read file " + inFile.getAbsolutePath(), ioe);
    } finally {
        FileUtils.close(in);
    }
}

private void handleError(String message) throws BuildException {
    if (failonerror) {
        throw new BuildException(message, getLocation());
    } else {
        log(message, Project.MSG_ERR);
    }
}

private void handleFileError(String message, Exception e) throws BuildException {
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
            validateOutputFile();
            os = new FileOutputStream(destfile);
            saveProperties(allProps, os);
        }
    } catch (IOException ioe) {
        handleWriteError(ioe);
    } finally {
        closeOutputStream(os);
    }
}

private void validateOutputFile() throws BuildException {
    if (destfile.exists() && destfile.isDirectory()) {
        handleError("destfile is a directory!");
    }

    if (destfile.exists() && !destfile.canWrite()) {
        handleError("Cannot write to the specified destfile!");
    }
}

private void handleWriteError(IOException ioe) throws BuildException {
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
            // ignore
        }
    }
}