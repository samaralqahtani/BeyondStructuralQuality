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
    addPropertySets(allProps);
    return allProps;
}

private void validateInFile() throws BuildException {
    if (inFile.exists() && inFile.isDirectory()) {
        handleError("srcfile is a directory!");
    }
    if (inFile.exists() && !inFile.canRead()) {
        handleError("Can not read from the specified srcfile!");
    }
}

private Hashtable loadPropertiesFromFile() throws BuildException {
    Properties props = new Properties();
    FileInputStream in = null;
    try {
        in = new FileInputStream(inFile);
        props.load(in);
    } catch (FileNotFoundException fnfe) {
        handleError("Could not find file " + inFile.getAbsolutePath(), fnfe);
    } catch (IOException ioe) {
        handleError("Could not read file " + inFile.getAbsolutePath(), ioe);
    } finally {
        if (in != null) {
            try {
                in.close();
            } catch (IOException e) {
                // ignore
            }
        }
    }
    return props;
}

private void addPropertySets(Hashtable allProps) {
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
        handleError(ioe.getMessage(), ioe);
    } finally {
        if (os != null) {
            try {
                os.close();
            } catch (IOException ex) {
                //ignore
            }
        }
    }
}

private void validateDestFile() throws BuildException {
    if (destfile.exists() && destfile.isDirectory()) {
        handleError("destfile is a directory!");
    }
    if (destfile.exists() && !destfile.canWrite()) {
        handleError("Can not write to the specified destfile!");
    }
}

private void handleError(String message) throws BuildException {
    if (failonerror) {
        throw new BuildException(message, getLocation());
    } else {
        log(message, Project.MSG_ERR);
    }
}

private void handleError(String message, Exception e) throws BuildException {
    if (failonerror) {
        throw new BuildException(message, e, getLocation());
    } else {
        log(message, Project.MSG_WARN);
    }
}