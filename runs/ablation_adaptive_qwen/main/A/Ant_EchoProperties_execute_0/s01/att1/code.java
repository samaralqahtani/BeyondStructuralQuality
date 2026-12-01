public void execute() throws BuildException {
    validateConfiguration();
    Hashtable allProps = loadProperties();
    savePropertiesToFile(allProps);
}

private void validateConfiguration() throws BuildException {
    if (prefix != null && regex != null) {
        throw new BuildException("Please specify either prefix"
                + " or regex, but not both", getLocation());
    }
}

private Hashtable loadProperties() throws BuildException {
    Hashtable allProps = new Hashtable();
    
    if (inFile == null && propertySets.size() == 0) {
        allProps.putAll(getProject().getProperties());
    } else if (inFile != null) {
        loadPropertiesFromFile(allProps);
    }
    
    loadPropertySetProperties(allProps);
    return allProps;
}

private void loadPropertiesFromFile(Hashtable allProps) throws BuildException {
    if (validateInputFile()) {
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
}

private boolean validateInputFile() throws BuildException {
    if (inFile.exists() && inFile.isDirectory()) {
        handleError("srcfile is a directory!", true);
        return false;
    }

    if (inFile.exists() && !inFile.canRead()) {
        handleError("Can not read from the specified srcfile!", true);
        return false;
    }
    
    return true;
}

private void loadPropertySetProperties(Hashtable allProps) {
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
            if (validateOutputFile()) {
                os = new FileOutputStream(destfile);
                saveProperties(allProps, os);
            }
        }
    } catch (IOException ioe) {
        if (failonerror) {
            throw new BuildException(ioe, getLocation());
        } else {
            log(ioe.getMessage(), Project.MSG_INFO);
        }
    } finally {
        closeOutputStream(os);
    }
}

private boolean validateOutputFile() throws BuildException {
    if (destfile.exists() && destfile.isDirectory()) {
        handleError("destfile is a directory!", true);
        return false;
    }

    if (destfile.exists() && !destfile.canWrite()) {
        handleError("Can not write to the specified destfile!", true);
        return false;
    }
    
    return true;
}

private void handleError(String message, boolean isError) throws BuildException {
    if (failonerror) {
        throw new BuildException(message, getLocation());
    } else {
        log(message, isError ? Project.MSG_ERR : Project.MSG_WARN);
    }
}

private void handleFileError(String message, Exception exception) throws BuildException {
    if (failonerror) {
        throw new BuildException(message, exception, getLocation());
    } else {
        log(message, Project.MSG_WARN);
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