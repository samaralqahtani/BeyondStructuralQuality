public void execute() throws BuildException {
    validatePrefixAndRegex();
    Hashtable allProps = loadProperties();
    savePropertiesToFile(allProps);
}

private void validatePrefixAndRegex() throws BuildException {
    if (prefix != null && regex != null) {
        throw new BuildException("Please specify either prefix or regex, but not both", getLocation());
    }
}

private Hashtable loadProperties() throws BuildException {
    Hashtable allProps = new Hashtable();
    if (inFile == null && propertySets.size() == 0) {
        allProps.putAll(getProject().getProperties());
    } else if (inFile != null) {
        validateInFile();
        allProps.putAll(loadPropertiesFromFile());
    }
    addPropertySetsToProperties(allProps);
    return allProps;
}

private void validateInFile() throws BuildException {
    if (inFile.exists() && inFile.isDirectory()) {
        handleException("srcfile is a directory!");
    }
    if (inFile.exists() && !inFile.canRead()) {
        handleException("Can not read from the specified srcfile!");
    }
}

private Properties loadPropertiesFromFile() throws BuildException {
    Properties props = new Properties();
    try (FileInputStream in = new FileInputStream(inFile)) {
        props.load(in);
    } catch (FileNotFoundException fnfe) {
        handleException("Could not find file " + inFile.getAbsolutePath(), fnfe);
    } catch (IOException ioe) {
        handleException("Could not read file " + inFile.getAbsolutePath(), ioe);
    }
    return props;
}

private void addPropertySetsToProperties(Hashtable allProps) {
    Enumeration e = propertySets.elements();
    while (e.hasMoreElements()) {
        PropertySet ps = (PropertySet) e.nextElement();
        allProps.putAll(ps.getProperties());
    }
}

private void savePropertiesToFile(Hashtable allProps) throws BuildException {
    try {
        if (destfile == null) {
            savePropertiesToStream(allProps, new ByteArrayOutputStream());
        } else {
            validateDestFile();
            savePropertiesToStream(allProps, new FileOutputStream(this.destfile));
        }
    } catch (IOException ioe) {
        handleException(ioe.getMessage(), ioe);
    }
}

private void validateDestFile() throws BuildException {
    if (destfile.exists() && destfile.isDirectory()) {
        handleException("destfile is a directory!");
    }
    if (destfile.exists() && !destfile.canWrite()) {
        handleException("Can not write to the specified destfile!");
    }
}

private void savePropertiesToStream(Hashtable allProps, OutputStream os) throws IOException {
    try (os) {
        saveProperties(allProps, os);
        log(os.toString(), Project.MSG_INFO);
    }
}

private void handleException(String message) throws BuildException {
    handleException(message, null);
}

private void handleException(String message, Exception e) throws BuildException {
    if (failonerror) {
        throw new BuildException(message, e, getLocation());
    } else {
        log(message, e != null ? Project.MSG_WARN : Project.MSG_ERR);
    }
}