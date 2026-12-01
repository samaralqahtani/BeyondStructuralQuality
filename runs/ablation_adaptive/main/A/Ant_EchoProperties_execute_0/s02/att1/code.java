public void execute() throws BuildException {
    validatePrefixAndRegex();
    Hashtable allProps = loadProperties();
    savePropertiesToFile(allProps);
}

private void validatePrefixAndRegex() {
    if (prefix != null && regex != null) {
        throw new BuildException("Please specify either prefix or regex, but not both", getLocation());
    }
}

private Hashtable loadProperties() {
    Hashtable allProps = new Hashtable();

    if (inFile == null && propertySets.size() == 0) {
        allProps.putAll(getProject().getProperties());
    } else if (inFile != null) {
        validateInFile();
        allProps.putAll(loadPropertiesFromFile());
    }

    Enumeration e = propertySets.elements();
    while (e.hasMoreElements()) {
        PropertySet ps = (PropertySet) e.nextElement();
        allProps.putAll(ps.getProperties());
    }

    return allProps;
}

private void validateInFile() {
    if (inFile.exists() && inFile.isDirectory()) {
        handleException("srcfile is a directory!");
    }

    if (inFile.exists() && !inFile.canRead()) {
        handleException("Can not read from the specified srcfile!");
    }
}

private Properties loadPropertiesFromFile() {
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

private void savePropertiesToFile(Hashtable allProps) {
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

private void validateDestFile() {
    if (destfile.exists() && destfile.isDirectory()) {
        handleException("destfile is a directory!");
    }

    if (destfile.exists() && !destfile.canWrite()) {
        handleException("Can not write to the specified destfile!");
    }
}

private void savePropertiesToStream(Hashtable allProps, OutputStream os) {
    try {
        saveProperties(allProps, os);
        if (os instanceof ByteArrayOutputStream) {
            log(os.toString(), Project.MSG_INFO);
        }
    } finally {
        try {
            os.close();
        } catch (IOException ex) {
            //ignore
        }
    }
}

private void handleException(String message) {
    if (failonerror) {
        throw new BuildException(message, getLocation());
    } else {
        log(message, Project.MSG_ERR);
    }
}

private void handleException(String message, Exception ex) {
    if (failonerror) {
        throw new BuildException(message, ex, getLocation());
    } else {
        log(message, Project.MSG_WARN);
    }
}