public void execute() throws BuildException {
    validateSelection();

    Hashtable allProps = new Hashtable();
    if (!loadProperties(allProps)) {
        return;
    }

    addPropertySetProperties(allProps);
    writeProperties(allProps);
}

private void validateSelection() throws BuildException {
    if (prefix != null && regex != null) {
        throw new BuildException(
            "Please specify either prefix or regex, but not both",
            getLocation());
    }
}

private boolean loadProperties(Hashtable allProps) throws BuildException {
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
        return handleInputError(
            "Could not find file " + inFile.getAbsolutePath(), ex);
    } catch (IOException ex) {
        return handleInputError(
            "Could not read file " + inFile.getAbsolutePath(), ex);
    } finally {
        FileUtils.close(in);
    }
}

private boolean validateSourceFile() throws BuildException {
    if (inFile.exists() && inFile.isDirectory()) {
        return handleFileError("srcfile is a directory!");
    }

    if (inFile.exists() && !inFile.canRead()) {
        return handleFileError(
            "Can not read from the specified srcfile!");
    }

    return true;
}

private boolean validateDestinationFile() throws BuildException {
    if (destfile.exists() && destfile.isDirectory()) {
        return handleFileError("destfile is a directory!");
    }

    if (destfile.exists() && !destfile.canWrite()) {
        return handleFileError(
            "Can not write to the specified destfile!");
    }

    return true;
}

private boolean handleFileError(String message) throws BuildException {
    if (failonerror) {
        throw new BuildException(message, getLocation());
    }

    log(message, Project.MSG_ERR);
    return false;
}

private boolean handleInputError(String message, IOException cause)
        throws BuildException {
    if (failonerror) {
        throw new BuildException(message, cause, getLocation());
    }

    log(message, Project.MSG_WARN);
    return false;
}

private void addPropertySetProperties(Hashtable allProps) {
    Enumeration propertySetEnumeration = propertySets.elements();
    while (propertySetEnumeration.hasMoreElements()) {
        PropertySet propertySet =
            (PropertySet) propertySetEnumeration.nextElement();
        allProps.putAll(propertySet.getProperties());
    }
}

private void writeProperties(Hashtable allProps) throws BuildException {
    OutputStream out = null;
    try {
        if (destfile == null) {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            out = buffer;
            saveProperties(allProps, out);
            log(buffer.toString(), Project.MSG_INFO);
        } else {
            if (!validateDestinationFile()) {
                return;
            }

            out = new FileOutputStream(destfile);
            saveProperties(allProps, out);
        }
    } catch (IOException ex) {
        handleOutputError(ex);
    } finally {
        closeOutputStream(out);
    }
}

private void handleOutputError(IOException cause) throws BuildException {
    if (failonerror) {
        throw new BuildException(cause, getLocation());
    }

    log(cause.getMessage(), Project.MSG_INFO);
}

private void closeOutputStream(OutputStream out) {
    if (out == null) {
        return;
    }

    try {
        out.close();
    } catch (IOException ex) {
        // Ignore errors while closing the output stream.
    }
}