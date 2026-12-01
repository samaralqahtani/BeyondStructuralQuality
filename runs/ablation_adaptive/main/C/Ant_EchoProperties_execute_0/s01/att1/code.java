public void execute() throws BuildException {
    if (prefix != null && regex != null) {
        throw new BuildException("Please specify either prefix"
                + " or regex, but not both", getLocation());
    }

    Hashtable allProps = new Hashtable();

    if (inFile == null && propertySets.size() == 0) {
        allProps.putAll(getProject().getProperties());
    } else if (inFile != null) {
        loadPropertiesFromFile(allProps);
    }

    addPropertySets(allProps);

    savePropertiesToFile(allProps);
}

private void loadPropertiesFromFile(Hashtable allProps) throws BuildException {
    validateInFile();

    FileInputStream in = null;
    try {
        in = new FileInputStream(inFile);
        Properties props = new Properties();
        props.load(in);
        allProps.putAll(props);
    } catch (FileNotFoundException fnfe) {
        handleException("Could not find file " + inFile.getAbsolutePath(), fnfe);
    } catch (IOException ioe) {
        handleException("Could not read file " + inFile.getAbsolutePath(), ioe);
    } finally {
        FileUtils.close(in);
    }
}

private void validateInFile() throws BuildException {
    if (inFile.exists() && inFile.isDirectory()) {
        handleException("srcfile is a directory!", null);
    }

    if (inFile.exists() && !inFile.canRead()) {
        handleException("Can not read from the specified srcfile!", null);
    }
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
        handleException(ioe.getMessage(), ioe);
    } finally {
        closeOutputStream(os);
    }
}

private void validateDestFile() throws BuildException {
    if (destfile.exists() && destfile.isDirectory()) {
        handleException("destfile is a directory!", null);
    }

    if (destfile.exists() && !destfile.canWrite()) {
        handleException("Can not write to the specified destfile!", null);
    }
}

private void handleException(String message, Exception e) throws BuildException {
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