public void execute() throws BuildException {
    if (hasBothPrefixAndRegex()) {
        throw new BuildException("Please specify either prefix"
                + " or regex, but not both", getLocation());
    }
    
    Hashtable allProps = loadAllProperties();
    if (allProps == null) {
        return;
    }
    
    writeProperties(allProps);
}

private boolean hasBothPrefixAndRegex() {
    return prefix != null && regex != null;
}

private Hashtable loadAllProperties() throws BuildException {
    Hashtable allProps = new Hashtable();
    
    if (inFile == null && propertySets.size() == 0) {
        allProps.putAll(getProject().getProperties());
    } else if (inFile != null) {
        if (!loadPropertiesFromFile(allProps)) {
            return null;
        }
    }
    
    loadPropertiesFromPropertySets(allProps);
    return allProps;
}

private boolean loadPropertiesFromFile(Hashtable allProps) throws BuildException {
    if (inFile.exists() && inFile.isDirectory()) {
        return handleFileError("srcfile is a directory!");
    }
    
    if (inFile.exists() && !inFile.canRead()) {
        return handleFileError("Can not read from the specified srcfile!");
    }
    
    FileInputStream in = null;
    try {
        in = new FileInputStream(inFile);
        Properties props = new Properties();
        props.load(in);
        allProps.putAll(props);
    } catch (FileNotFoundException fnfe) {
        return handleIOError("Could not find file " + inFile.getAbsolutePath(), fnfe);
    } catch (IOException ioe) {
        return handleIOError("Could not read file " + inFile.getAbsolutePath(), ioe);
    } finally {
        FileUtils.close(in);
    }
    return true;
}

private void loadPropertiesFromPropertySets(Hashtable allProps) {
    Enumeration e = propertySets.elements();
    while (e.hasMoreElements()) {
        PropertySet ps = (PropertySet) e.nextElement();
        allProps.putAll(ps.getProperties());
    }
}

private boolean handleFileError(String message) {
    if (failonerror) {
        throw new BuildException(message, getLocation());
    } else {
        log(message, Project.MSG_ERR);
    }
    return false;
}

private boolean handleIOError(String message, Exception ex) {
    if (failonerror) {
        throw new BuildException(message, ex, getLocation());
    } else {
        log(message, Project.MSG_WARN);
    }
    return false;
}

private void writeProperties(Hashtable allProps) {
    OutputStream os = null;
    try {
        if (destfile == null) {
            os = new ByteArrayOutputStream();
            saveProperties(allProps, os);
            log(os.toString(), Project.MSG_INFO);
        } else {
            if (!validateDestFile()) {
                return;
            }
            os = new FileOutputStream(destfile);
            saveProperties(allProps, os);
        }
    } catch (IOException ioe) {
        handleIOException(ioe);
    } finally {
        closeOutputStream(os);
    }
}

private boolean validateDestFile() {
    if (destfile.exists() && destfile.isDirectory()) {
        return handleFileError("destfile is a directory!");
    }
    
    if (destfile.exists() && !destfile.canWrite()) {
        return handleFileError("Can not write to the specified destfile!");
    }
    return true;
}

private void handleIOException(IOException ioe) {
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