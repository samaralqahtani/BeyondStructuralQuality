public void execute() throws BuildException {
    validatePropertySelection();

    Hashtable allProps = new Hashtable();
    if (!loadProperties(allProps)) {
        return;
    }

    addPropertySets(allProps);
    writeProperties(allProps);
}

private void validatePropertySelection() {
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
        return handleSourceError(
            "Could not find file " + inFile.getAbsolutePath(), ex);
    } catch (IOException ex) {
        return handleSourceError(
            "Could not read file " + inFile.getAbsolutePath(), ex);
    } finally {
        FileUtils.close(input);
    }
}

private boolean validateSourceFile() {
    if (inFile.exists() && inFile.isDirectory()) {
        return handleFileError(
            "srcfile is a directory!", Project.MSG_ERR);
    }

    if (inFile.exists() && !inFile.canRead()) {
        return handleFileError(
            "Can not read from the specified srcfile!", Project.MSG_ERR);
    }

    return true;
}

private boolean handleSourceError(String message, IOException cause) {
    if (failonerror) {
        throw new BuildException(message, cause, getLocation());
    }

    log(message, Project.MSG_WARN);
    return false;
}

private boolean handleFileError(String message, int logLevel) {
    if (failonerror) {
        throw new BuildException(message, getLocation());
    }

    log(message, logLevel);
    return false;
}

private void addPropertySets(Hashtable allProps) {
    Enumeration propertySetIterator = propertySets.elements();
    while (propertySetIterator.hasMoreElements()) {
        PropertySet propertySet =
            (PropertySet) propertySetIterator.nextElement();
        allProps.putAll(propertySet.getProperties());
    }
}

private void writeProperties(Hashtable allProps) {
    OutputStream output = null;
    try {
        if (destfile == null) {
            output = new ByteArrayOutputStream();
            saveProperties(allProps, output);
            log(output.toString(), Project.MSG_INFO);
            return;
        }

        if (!validateDestinationFile()) {
            return;
        }

        output = new FileOutputStream(destfile);
        saveProperties(allProps, output);
    } catch (IOException ex) {
        handleOutputError(ex);
    } finally {
        closeOutput(output);
    }
}

private boolean validateDestinationFile() {
    if (destfile.exists() && destfile.isDirectory()) {
        return handleFileError(
            "destfile is a directory!", Project.MSG_ERR);
    }

    if (destfile.exists() && !destfile.canWrite()) {
        return handleFileError(
            "Can not write to the specified destfile!", Project.MSG_ERR);
    }

    return true;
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
        // Ignore close failures to preserve the original behavior.
    }
}