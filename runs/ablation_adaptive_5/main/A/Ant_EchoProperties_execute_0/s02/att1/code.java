public void execute() throws BuildException {
    validateConfiguration();

    Hashtable allProps = new Hashtable();
    if (!loadProperties(allProps)) {
        return;
    }

    addPropertySets(allProps);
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
        if (propertySets.isEmpty()) {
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
        return handleFileError("srcfile is a directory!");
    }

    if (inFile.exists() && !inFile.canRead()) {
        return handleFileError(
                "Can not read from the specified srcfile!");
    }

    return true;
}

private void addPropertySets(Hashtable allProps) {
    Enumeration propertySetElements = propertySets.elements();
    while (propertySetElements.hasMoreElements()) {
        PropertySet propertySet =
                (PropertySet) propertySetElements.nextElement();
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
    } catch (IOException exception) {
        handleOutputError(exception);
    } finally {
        closeQuietly(output);
    }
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

private boolean handleInputError(String message, IOException exception) {
    if (failonerror) {
        throw new BuildException(message, exception, getLocation());
    }

    log(message, Project.MSG_WARN);
    return false;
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
        // Ignore close failures to preserve the original behavior.
    }
}