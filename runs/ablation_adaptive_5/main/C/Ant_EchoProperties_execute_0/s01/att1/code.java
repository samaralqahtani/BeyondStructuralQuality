public void execute() throws BuildException {
    validateSelectionCriteria();

    Hashtable allProps = new Hashtable();
    if (!loadProperties(allProps)) {
        return;
    }

    addPropertySetProperties(allProps);
    writeProperties(allProps);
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

    FileInputStream input = null;
    try {
        input = new FileInputStream(inFile);
        Properties properties = new Properties();
        properties.load(input);
        allProps.putAll(properties);
        return true;
    } catch (FileNotFoundException ex) {
        return handleInputError(
            "Could not find file " + inFile.getAbsolutePath(), ex);
    } catch (IOException ex) {
        return handleInputError(
            "Could not read file " + inFile.getAbsolutePath(), ex);
    } finally {
        FileUtils.close(input);
    }
}

private boolean validateSourceFile() {
    if (inFile.exists() && inFile.isDirectory()) {
        return handleFileError("srcfile is a directory!");
    }

    if (inFile.exists() && !inFile.canRead()) {
        return handleFileError(
            "Can not read from the specified srcfile!");
    }

    return true;
}

private boolean validateDestinationFile() {
    if (destfile.exists() && destfile.isDirectory()) {
        return handleFileError("destfile is a directory!");
    }

    if (destfile.exists() && !destfile.canWrite()) {
        return handleFileError(
            "Can not write to the specified destfile!");
    }

    return true;
}

private boolean handleFileError(String message) {
    if (failonerror) {
        throw new BuildException(message, getLocation());
    }

    log(message, Project.MSG_ERR);
    return false;
}

private boolean handleInputError(String message, IOException cause) {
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

private void writeProperties(Hashtable allProps) {
    if (destfile != null && !validateDestinationFile()) {
        return;
    }

    OutputStream output = null;
    try {
        if (destfile == null) {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            output = buffer;
            saveProperties(allProps, output);
            log(buffer.toString(), Project.MSG_INFO);
        } else {
            output = new FileOutputStream(destfile);
            saveProperties(allProps, output);
        }
    } catch (IOException ex) {
        handleOutputError(ex);
    } finally {
        closeOutput(output);
    }
}

private void handleOutputError(IOException cause) {
    if (failonerror) {
        throw new BuildException(cause, getLocation());
    }

    log(cause.getMessage(), Project.MSG_INFO);
}

private void closeOutput(OutputStream output) {
    if (output == null) {
        return;
    }

    try {
        output.close();
    } catch (IOException ex) {
        // Ignore errors while closing the output.
    }
}