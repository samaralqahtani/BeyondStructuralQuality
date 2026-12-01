public void execute() throws BuildException {
    if (prefix != null && regex != null) {
        throw new BuildException("Please specify either prefix or regex, but not both", getLocation());
    }

    Hashtable allProps = new Hashtable();

    if (inFile == null && propertySets.size() == 0) {
        allProps.putAll(getProject().getProperties());
    } else if (inFile != null) {
        loadPropertiesFromFile(allProps);
    }

    Enumeration e = propertySets.elements();
    while (e.hasMoreElements()) {
        PropertySet ps = (PropertySet) e.nextElement();
        allProps.putAll(ps.getProperties());
    }

    savePropertiesToFile(allProps);
}

private void loadPropertiesFromFile(Hashtable allProps) throws BuildException {
    validateFile(inFile, "srcfile");

    try (FileInputStream in = new FileInputStream(inFile)) {
        Properties props = new Properties();
        props.load(in);
        allProps.putAll(props);
    } catch (FileNotFoundException fnfe) {
        handleException("Could not find file " + inFile.getAbsolutePath(), fnfe, Project.MSG_WARN);
    } catch (IOException ioe) {
        handleException("Could not read file " + inFile.getAbsolutePath(), ioe, Project.MSG_WARN);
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
            validateFile(destfile, "destfile");
            os = new FileOutputStream(this.destfile);
            saveProperties(allProps, os);
        }
    } catch (IOException ioe) {
        handleException(ioe.getMessage(), ioe, Project.MSG_INFO);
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

private void validateFile(File file, String fileName) throws BuildException {
    if (file.exists() && file.isDirectory()) {
        handleException(fileName + " is a directory!", null, Project.MSG_ERR);
    }

    if (file.exists() && !file.canRead()) {
        handleException("Can not read from the specified " + fileName + "!", null, Project.MSG_ERR);
    }
}

private void handleException(String message, Exception e, int logLevel) throws BuildException {
    if (failonerror) {
        throw new BuildException(message, e, getLocation());
    } else {
        log(message, logLevel);
    }
}