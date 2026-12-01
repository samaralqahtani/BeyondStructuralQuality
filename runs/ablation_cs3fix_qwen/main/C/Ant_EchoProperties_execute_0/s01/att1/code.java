public void execute() throws BuildException {
    if (prefix != null && regex != null) {
        throw new BuildException("Please specify either prefix"
                + " or regex, but not both", getLocation());
    }
    
    try {
        Hashtable allProps = loadProperties();
        savePropertiesToFile(allProps);
    } catch (IOException ioe) {
        handleIOException(ioe);
    }
}

private Hashtable loadProperties() throws BuildException, IOException {
    Hashtable allProps = new Hashtable();
    
    if (inFile == null && propertySets.size() == 0) {
        // add ant properties
        allProps.putAll(getProject().getProperties());
    } else if (inFile != null) {
        loadPropertiesFromFile(allProps);
    }
    
    loadPropertiesFromPropertySets(allProps);
    return allProps;
}

private void loadPropertiesFromFile(Hashtable allProps) throws BuildException, IOException {
    if (inFile.exists() && inFile.isDirectory()) {
        handleFileError("srcfile is a directory!");
        return;
    }

    if (inFile.exists() && !inFile.canRead()) {
        handleFileError("Can not read from the specified srcfile!");
        return;
    }

    FileInputStream in = null;
    try {
        in = new FileInputStream(inFile);
        Properties props = new Properties();
        props.load(in);
        allProps.putAll(props);
    } finally {
        FileUtils.close(in);
    }
}

private void loadPropertiesFromPropertySets(Hashtable allProps) {
    Enumeration e = propertySets.elements();
    while (e.hasMoreElements()) {
        PropertySet ps = (PropertySet) e.nextElement();
        allProps.putAll(ps.getProperties());
    }
}

private void savePropertiesToFile(Hashtable allProps) throws IOException {
    OutputStream os = null;
    try {
        if (destfile == null) {
            os = new ByteArrayOutputStream();
            saveProperties(allProps, os);
            log(os.toString(), Project.MSG_INFO);
        } else {
            validateDestinationFile();
            os = new FileOutputStream(destfile);
            saveProperties(allProps, os);
        }
    } finally {
        closeOutputStream(os);
    }
}

private void validateDestinationFile() throws BuildException {
    if (destfile.exists() && destfile.isDirectory()) {
        handleFileError("destfile is a directory!");
    }

    if (destfile.exists() && !destfile.canWrite()) {
        handleFileError("Can not write to the specified destfile!");
    }
}

private void handleFileError(String message) throws BuildException {
    if (failonerror) {
        throw new BuildException(message, getLocation());
    } else {
        log(message, Project.MSG_ERR);
    }
}

private void handleIOException(IOException ioe) throws BuildException {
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
            //ignore
        }
    }
}