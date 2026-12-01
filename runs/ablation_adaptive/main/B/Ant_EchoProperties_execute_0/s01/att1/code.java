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
    loadPropertiesFromPropertySets(allProps);
    return allProps;
}

private void validateInFile() throws BuildException {
    if (inFile.exists() && inFile.isDirectory()) {
        handleFileError("srcfile is a directory!");
    }
    if (inFile.exists() && !inFile.canRead()) {
        handleFileError("Can not read from the specified srcfile!");
    }
}

private Hashtable loadPropertiesFromFile() throws BuildException {
    FileInputStream in = null;
    Properties props = new Properties();
    try {
        in = new FileInputStream(inFile);
        props.load(in);
    } catch (FileNotFoundException fnfe) {
        handleFileError("Could not find file " + inFile.getAbsolutePath(), fnfe);
    } catch (IOException ioe) {
        handleFileError("Could not read file " + inFile.getAbsolutePath(), ioe);
    } finally {
        FileUtils.close(in);
    }
    return props;
}

private void loadPropertiesFromPropertySets(Hashtable allProps) {
    Enumeration e = propertySets.elements();
    while (e.hasMoreElements()) {
        PropertySet ps = (PropertySet) e.nextElement();
        allProps.putAll(ps.getProperties());
    }
}

private void savePropertiesToFile(Hashtable allProps) throws BuildException {
    OutputStream os = null;
    try {
        if (destfile == null) {
            os = new ByteArrayOutputStream();
            saveProperties(allProps, os);
            log(os.toString(), Project.MSG_INFO);
        } else {
            validateDestFile();
            os = new FileOutputStream(this.destfile);
            saveProperties(allProps, os);
        }
    } catch (IOException ioe) {
        handleFileError(ioe.getMessage(), ioe);
    } finally {
        closeOutputStream(os);
    }
}

private void validateDestFile() throws BuildException {
    if (destfile.exists() && destfile.isDirectory()) {
        handleFileError("destfile is a directory!");
    }
    if (destfile.exists() && !destfile.canWrite()) {
        handleFileError("Can not write to the specified destfile!");
    }
}

private void handleFileError(String message) throws BuildException {
    handleFileError(message, null);
}

private void handleFileError(String message, Exception e) throws BuildException {
    if (failonerror) {
        throw new BuildException(message, e, getLocation());
    } else {
        log(message, Project.MSG_ERR);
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