public void execute() throws BuildException {
    if (prefix != null && regex != null) {
        throw new BuildException("Please specify either prefix"
                + " or regex, but not both", getLocation());
    }
    
    Hashtable allProps = loadProperties();
    if (allProps == null) {
        return;
    }
    
    savePropertiesToFile(allProps);
}

private Hashtable loadProperties() throws BuildException {
    Hashtable allProps = new Hashtable();

    if (inFile == null && propertySets.size() == 0) {
        // add ant properties
        allProps.putAll(getProject().getProperties());
    } else if (inFile != null) {
        if (!validateAndLoadSourceFile(allProps)) {
            return null;
        }
    }

    Enumeration e = propertySets.elements();
    while (e.hasMoreElements()) {
        PropertySet ps = (PropertySet) e.nextElement();
        allProps.putAll(ps.getProperties());
    }
    
    return allProps;
}

private boolean validateAndLoadSourceFile(Hashtable allProps) throws BuildException {
    if (inFile.exists() && inFile.isDirectory()) {
        String message = "srcfile is a directory!";
        if (failonerror) {
            throw new BuildException(message, getLocation());
        } else {
            log(message, Project.MSG_ERR);
        }
        return false;
    }

    if (inFile.exists() && !inFile.canRead()) {
        String message = "Can not read from the specified srcfile!";
        if (failonerror) {
            throw new BuildException(message, getLocation());
        } else {
            log(message, Project.MSG_ERR);
        }
        return false;
    }

    FileInputStream in = null;
    try {
        in = new FileInputStream(inFile);
        Properties props = new Properties();
        props.load(in);
        allProps.putAll(props);
    } catch (FileNotFoundException fnfe) {
        String message =
            "Could not find file " + inFile.getAbsolutePath();
        if (failonerror) {
            throw new BuildException(message, fnfe, getLocation());
        } else {
            log(message, Project.MSG_WARN);
        }
        return false;
    } catch (IOException ioe) {
        String message =
            "Could not read file " + inFile.getAbsolutePath();
        if (failonerror) {
            throw new BuildException(message, ioe, getLocation());
        } else {
            log(message, Project.MSG_WARN);
        }
        return false;
    } finally {
        FileUtils.close(in);
    }
    return true;
}

private void savePropertiesToFile(Hashtable allProps) throws BuildException {
    OutputStream os = null;
    try {
        if (destfile == null) {
            os = new ByteArrayOutputStream();
            saveProperties(allProps, os);
            log(os.toString(), Project.MSG_INFO);
        } else {
            if (!validateDestinationFile()) {
                return;
            }
            os = new FileOutputStream(this.destfile);
            saveProperties(allProps, os);
        }
    } catch (IOException ioe) {
        if (failonerror) {
            throw new BuildException(ioe, getLocation());
        } else {
            log(ioe.getMessage(), Project.MSG_INFO);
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

private boolean validateDestinationFile() throws BuildException {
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