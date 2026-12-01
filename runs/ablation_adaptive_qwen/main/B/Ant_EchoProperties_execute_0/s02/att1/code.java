public void execute() throws BuildException {
    if (prefix != null && regex != null) {
        throw new BuildException("Please specify either prefix"
                + " or regex, but not both", getLocation());
    }
    
    Hashtable allProps = loadProperties();
    if (allProps == null) {
        return;
    }
    
    writeProperties(allProps);
}

private Hashtable loadProperties() throws BuildException {
    Hashtable allProps = new Hashtable();
    
    if (inFile == null && propertySets.size() == 0) {
        allProps.putAll(getProject().getProperties());
    } else if (inFile != null) {
        if (!validateAndLoadFileProperties(allProps)) {
            return null;
        }
    }
    
    addPropertySetProperties(allProps);
    return allProps;
}

private boolean validateAndLoadFileProperties(Hashtable allProps) throws BuildException {
    if (inFile.exists() && inFile.isDirectory()) {
        return handleFileError("srcfile is a directory!");
    }
    
    if (inFile.exists() && !inFile.canRead()) {
        return handleFileError("Can not read from the specified srcfile!");
    }
    
    return loadFileProperties(allProps);
}

private boolean handleFileError(String message) throws BuildException {
    if (failonerror) {
        throw new BuildException(message, getLocation());
    } else {
        log(message, Project.MSG_ERR);
    }
    return false;
}

private boolean loadFileProperties(Hashtable allProps) throws BuildException {
    FileInputStream in = null;
    try {
        in = new FileInputStream(inFile);
        Properties props = new Properties();
        props.load(in);
        allProps.putAll(props);
        return true;
    } catch (FileNotFoundException fnfe) {
        String message = "Could not find file " + inFile.getAbsolutePath();
        if (failonerror) {
            throw new BuildException(message, fnfe, getLocation());
        } else {
            log(message, Project.MSG_WARN);
        }
        return false;
    } catch (IOException ioe) {
        String message = "Could not read file " + inFile.getAbsolutePath();
        if (failonerror) {
            throw new BuildException(message, ioe, getLocation());
        } else {
            log(message, Project.MSG_WARN);
        }
        return false;
    } finally {
        FileUtils.close(in);
    }
}

private void addPropertySetProperties(Hashtable allProps) {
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
            if (!validateDestination()) {
                return;
            }
            os = new FileOutputStream(destfile);
            saveProperties(allProps, os);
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

private boolean validateDestination() throws BuildException {
    if (destfile.exists() && destfile.isDirectory()) {
        return handleFileError("destfile is a directory!");
    }
    
    if (destfile.exists() && !destfile.canWrite()) {
        return handleFileError("Can not write to the specified destfile!");
    }
    
    return true;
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