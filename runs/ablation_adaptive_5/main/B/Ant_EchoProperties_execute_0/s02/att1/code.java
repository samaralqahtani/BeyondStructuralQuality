public void execute() throws BuildException {
    validateSelectionCriteria();

    Hashtable allProps = new Hashtable();
    if (!loadProperties(allProps)) {
        return;
    }

    addPropertySetProperties(allProps);

    if (!writeProperties(allProps)) {
        return;
    }
}

private void validateSelectionCriteria() {
    if (prefix != null && regex != null) {
        throw new BuildException(
            "Please specify either prefix or regex, but not both",
            getLocation());
    }
}

private boolean loadProperties(Hashtable allProps) {
    if (inFile == null) {
        if (propertySets.size() == 0) {
            allProps.putAll(getProject().getProperties());
        }
        return true;
    }

    if (!validateSourceFile()) {
        return false;
    }

    FileInputStream in = null;
    try {
        in = new FileInputStream(inFile);
        Properties props = new Properties();
        props.load(in);
        allProps.putAll(props);
        return true;
    } catch (FileNotFoundException ex) {
        return handleSourceFailure(
            "Could not find file " + inFile.getAbsolutePath(), ex);
    } catch (IOException ex) {
        return handleSourceFailure(
            "Could not read file " + inFile.getAbsolutePath(), ex);
    } finally {
        FileUtils.close(in);
    }
}

private boolean validateSourceFile() {
    if (inFile.exists() && inFile.isDirectory()) {
        return handleValidationFailure(
            "srcfile is a directory!", Project.MSG_ERR);
    }

    if (inFile.exists() && !inFile.canRead()) {
        return handleValidationFailure(
            "Can not read from the specified srcfile!", Project.MSG_ERR);
    }

    return true;
}

private boolean handleSourceFailure(String message, IOException cause) {
    if (failonerror) {
        throw new BuildException(message, cause, getLocation());
    }

    log(message, Project.MSG_WARN);
    return false;
}

private void addPropertySetProperties(Hashtable allProps) {
    Enumeration propertySetElements = propertySets.elements();
    while (propertySetElements.hasMoreElements()) {
        PropertySet propertySet =
            (PropertySet) propertySetElements.nextElement();
        allProps.putAll(propertySet.getProperties());
    }
}

private boolean writeProperties(Hashtable allProps) {
    if (destfile != null && !validateDestinationFile()) {
        return false;
    }

    OutputStream output = null;
    try {
        output = createOutputStream();
        saveProperties(allProps, output);

        if (destfile == null) {
            log(output.toString(), Project.MSG_INFO);
        }
        return true;
    } catch (IOException ex) {
        if (failonerror) {
            throw new BuildException(ex, getLocation());
        }

        log(ex.getMessage(), Project.MSG_INFO);
        return false;
    } finally {
        closeOutputStream(output);
    }
}

private boolean validateDestinationFile() {
    if (destfile.exists() && destfile.isDirectory()) {
        return handleValidationFailure(
            "destfile is a directory!", Project.MSG_ERR);
    }

    if (destfile.exists() && !destfile.canWrite()) {
        return handleValidationFailure(
            "Can not write to the specified destfile!", Project.MSG_ERR);
    }

    return true;
}

private boolean handleValidationFailure(String message, int logLevel) {
    if (failonerror) {
        throw new BuildException(message, getLocation());
    }

    log(message, logLevel);
    return false;
}

private OutputStream createOutputStream() throws IOException {
    if (destfile == null) {
        return new ByteArrayOutputStream();
    }
    return new FileOutputStream(destfile);
}

private void closeOutputStream(OutputStream output) {
    if (output == null) {
        return;
    }

    try {
        output.close();
    } catch (IOException ex) {
        // Ignore errors while closing.
    }
}