public void execute() throws BuildException {
    validateConfiguration();

    Hashtable allProps = new Hashtable();
    if (!loadProperties(allProps)) {
        return;
    }

    addPropertySetProperties(allProps);
    writeProperties(allProps);
}

private void validateConfiguration() {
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

    if (!validateInputFile()) {
        return false;
    }

    FileInputStream input = null;
    try {
        input = new FileInputStream(inFile);
        Properties properties = new Properties();
        properties.load(input);
        allProps.putAll(properties);
        return true;
    } catch (FileNotFoundException exception) {
        return handleInputError(
                "Could not find file " + inFile.getAbsolutePath(),
                exception);
    } catch (IOException exception) {
        return handleInputError(
                "Could not read file " + inFile.getAbsolutePath(),
                exception);
    } finally {
        FileUtils.close(input);
    }
}

private boolean validateInputFile() {
    if (inFile.exists() && inFile.isDirectory()) {
        return handleFileValidationError("srcfile is a directory!");
    }

    if (inFile.exists() && !inFile.canRead()) {
        return handleFileValidationError(
                "Can not read from the specified srcfile!");
    }

    return true;
}

private boolean handleInputError(String message, IOException exception) {
    if (failonerror) {
        throw new BuildException(message, exception, getLocation());
    }

    log(message, Project.MSG_WARN);
    return false;
}

private boolean handleFileValidationError(String message) {
    if (failonerror) {
        throw new BuildException(message, getLocation());
    }

    log(message, Project.MSG_ERR);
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
    if (destfile == null) {
        writePropertiesToLog(allProps);
        return;
    }

    if (!validateDestinationFile()) {
        return;
    }

    writePropertiesToFile(allProps);
}

private void writePropertiesToLog(Hashtable allProps) {
    ByteArrayOutputStream output = new ByteArrayOutputStream();
    try {
        saveProperties(allProps, output);
        log(output.toString(), Project.MSG_INFO);
    } catch (IOException exception) {
        handleOutputError(exception);
    } finally {
        closeQuietly(output);
    }
}

private void writePropertiesToFile(Hashtable allProps) {
    OutputStream output = null;
    try {
        output = new FileOutputStream(destfile);
        saveProperties(allProps, output);
    } catch (IOException exception) {
        handleOutputError(exception);
    } finally {
        closeQuietly(output);
    }
}

private boolean validateDestinationFile() {
    if (destfile.exists() && destfile.isDirectory()) {
        return handleFileValidationError("destfile is a directory!");
    }

    if (destfile.exists() && !destfile.canWrite()) {
        return handleFileValidationError(
                "Can not write to the specified destfile!");
    }

    return true;
}

private void handleOutputError(IOException exception) {
    if (failonerror) {
        throw new BuildException(exception, getLocation());
    }

    log(exception.getMessage(), Project.MSG_INFO);
}

private void closeQuietly(OutputStream output) {
    if (output == null) {
        return;
    }

    try {
        output.close();
    } catch (IOException ignored) {
        // Ignore close failures.
    }
}