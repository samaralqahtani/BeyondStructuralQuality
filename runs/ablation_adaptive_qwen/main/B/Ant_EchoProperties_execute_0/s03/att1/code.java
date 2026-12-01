public void execute() throws BuildException {
    if (prefix != null && regex != null) {
        throw new BuildException("Please specify either prefix"
                + " or regex, but not both", getLocation());
    }
    
    try {
        Hashtable allProps = loadProperties();
        if (allProps == null) {
            return; // Error occurred and failonerror was false
        }
        
        writeProperties(allProps);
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
        Hashtable fileProps = loadPropertiesFromFile();
        if (fileProps == null) {
            return null; // Error occurred and failonerror was false
        }
        allProps.putAll(fileProps);
    }
    
    Enumeration e = propertySets.elements();
    while (e.hasMoreElements()) {
        PropertySet ps = (PropertySet) e.nextElement();
        allProps.putAll(ps.getProperties());
    }
    
    return allProps;
}

private Hashtable loadPropertiesFromFile() throws BuildException, IOException {
    if (inFile.exists() && inFile.isDirectory()) {
        String message = "srcfile is a directory!";
        if (failonerror) {
            throw new BuildException(message, getLocation());
        } else {
            log(message, Project.MSG_ERR);
            return null;
        }
    }

    if (inFile.exists() && !inFile.canRead()) {
        String message = "Can not read from the specified srcfile!";
        if (failonerror) {
            throw new BuildException(message, getLocation());
        } else {
            log(message, Project.MSG_ERR);
            return null;
        }
    }

    FileInputStream in = null;
    try {
        in = new FileInputStream(inFile);
        Properties props = new Properties();
        props.load(in);
        Hashtable result = new Hashtable();
        result.putAll(props);
        return result;
    } catch (FileNotFoundException fnfe) {
        String message =
            "Could not find file " + inFile.getAbsolutePath();
        if (failonerror) {
            throw new BuildException(message, fnfe, getLocation());
        } else {
            log(message, Project.MSG_WARN);
            return null;
        }
    } catch (IOException ioe) {
        String message =
            "Could not read file " + inFile.getAbsolutePath();
        if (failonerror) {
            throw new BuildException(message, ioe, getLocation());
        } else {
            log(message, Project.MSG_WARN);
            return null;
        }
    } finally {
        FileUtils.close(in);
    }
}

private void writeProperties(Hashtable allProps) throws BuildException, IOException {
    OutputStream os = null;
    try {
        if (destfile == null) {
            os = new ByteArrayOutputStream();
            saveProperties(allProps, os);
            log(os.toString(), Project.MSG_INFO);
        } else {
            if (validateDestFile()) {
                os = new FileOutputStream(this.destfile);
                saveProperties(allProps, os);
            } else {
                return; // Error occurred and failonerror was false
            }
        }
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

private boolean validateDestFile() throws BuildException {
    if (destfile.exists() && destfile.isDirectory()) {
        String message = "destfile is a directory!";
        if (failonerror) {
            throw new BuildException(message, getLocation());
        } else {
            log(message, Project.MSG_ERR);
        }
        return false;
    }

    if (destfile.exists() && !destfile.canWrite()) {
        String message =
            "Can not write to the specified destfile!";
        if (failonerror) {
            throw new BuildException(message, getLocation());
        } else {
            log(message, Project.MSG_ERR);
        }
        return false;
    }
    
    return true;
}

private void handleIOException(IOException ioe) throws BuildException {
    if (failonerror) {
        throw new BuildException(ioe, getLocation());
    } else {
        log(ioe.getMessage(), Project.MSG_INFO);
    }
}