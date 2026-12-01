public void execute() throws BuildException {
    validateConfiguration();
    
    Hashtable<String, Object> allProps = loadProperties();
    if (allProps == null) {
        return; // Error occurred and failonerror is false
    }
    
    savePropertiesToFile(allProps);
}

private void validateConfiguration() throws BuildException {
    if (prefix != null && regex != null) {
        throw new BuildException("Please specify either prefix"
                + " or regex, but not both", getLocation());
    }
}

private Hashtable<String, Object> loadProperties() throws BuildException {
    Hashtable<String, Object> allProps = new Hashtable<>();
    
    try {
        if (inFile == null && propertySets.size() == 0) {
            loadAntProperties(allProps);
        } else if (inFile != null) {
            if (!loadPropertiesFromFile(allProps)) {
                return null; // Error occurred and failonerror is false
            }
        }
        
        loadPropertySetProperties(allProps);
        return allProps;
    } catch (BuildException e) {
        throw e;
    } catch (Exception e) {
        if (failonerror) {
            throw new BuildException(e, getLocation());
        } else {
            log(e.getMessage(), Project.MSG_INFO);
            return null;
        }
    }
}

private void loadAntProperties(Hashtable<String, Object> allProps) {
    allProps.putAll(getProject().getProperties());
}

private boolean loadPropertiesFromFile(Hashtable<String, Object> allProps) throws BuildException {
    if (inFile.exists() && inFile.isDirectory()) {
        return handleError("srcfile is a directory!");
    }

    if (inFile.exists() && !inFile.canRead()) {
        return handleError("Can not read from the specified srcfile!");
    }

    try (FileInputStream in = new FileInputStream(inFile)) {
        Properties props = new Properties();
        props.load(in);
        allProps.putAll(props);
        return true;
    } catch (FileNotFoundException fnfe) {
        return handleWarning("Could not find file " + inFile.getAbsolutePath(), fnfe);
    } catch (IOException ioe) {
        return handleWarning("Could not read file " + inFile.getAbsolutePath(), ioe);
    }
}

private void loadPropertySetProperties(Hashtable<String, Object> allProps) {
    Enumeration<?> e = propertySets.elements();
    while (e.hasMoreElements()) {
        PropertySet ps = (PropertySet) e.nextElement();
        allProps.putAll(ps.getProperties());
    }
}

private void savePropertiesToFile(Hashtable<String, Object> allProps) throws BuildException {
    if (destfile == null) {
        saveToOutputStream(allProps, new ByteArrayOutputStream());
    } else {
        if (!validateDestFile()) {
            return;
        }
        try (FileOutputStream fos = new FileOutputStream(destfile)) {
            saveToOutputStream(allProps, fos);
        } catch (IOException ioe) {
            handleIOException(ioe);
        }
    }
}

private boolean validateDestFile() throws BuildException {
    if (destfile.exists() && destfile.isDirectory()) {
        return handleError("destfile is a directory!");
    }

    if (destfile.exists() && !destfile.canWrite()) {
        return handleError("Can not write to the specified destfile!");
    }
    
    return true;
}

private void saveToOutputStream(Hashtable<String, Object> allProps, OutputStream os) throws BuildException {
    try {
        saveProperties(allProps, os);
        if (os instanceof ByteArrayOutputStream) {
            log(os.toString(), Project.MSG_INFO);
        }
    } catch (IOException ioe) {
        handleIOException(ioe);
    }
}

private void handleIOException(IOException ioe) throws BuildException {
    if (failonerror) {
        throw new BuildException(ioe, getLocation());
    } else {
        log(ioe.getMessage(), Project.MSG_INFO);
    }
}

private boolean handleError(String message) throws BuildException {
    if (failonerror) {
        throw new BuildException(message, getLocation());
    } else {
        log(message, Project.MSG_ERR);
        return false;
    }
}

private boolean handleWarning(String message, Exception e) throws BuildException {
    if (failonerror) {
        throw new BuildException(message, e, getLocation());
    } else {
        log(message, Project.MSG_WARN);
        return false;
    }
}