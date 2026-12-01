public void execute() throws BuildException {
    validatePrefixAndRegex();
    Hashtable<String, String> allProps = loadProperties();
    processPropertySets(allProps);
    writePropertiesToFile(allProps);
}

private void validatePrefixAndRegex() throws BuildException {
    if (prefix != null && regex != null) {
        throw new BuildException("Please specify either prefix or regex, but not both", getLocation());
    }
}

private Hashtable<String, String> loadProperties() throws BuildException {
    Hashtable<String, String> allProps = new Hashtable<>();

    if (inFile == null && propertySets.isEmpty()) {
        allProps.putAll(getProject().getProperties());
    } else if (inFile != null) {
        validateInputFile();
        loadPropertiesFromFile(allProps);
    }

    return allProps;
}

private void validateInputFile() throws BuildException {
    if (inFile.exists() && inFile.isDirectory()) {
        handleError("srcfile is a directory!");
    }

    if (inFile.exists() && !inFile.canRead()) {
        handleError("Cannot read from the specified srcfile!");
    }
}

private void loadPropertiesFromFile(Hashtable<String, String> allProps) throws BuildException {
    try (FileInputStream in = new FileInputStream(inFile)) {
        Properties props = new Properties();
        props.load(in);
        allProps.putAll((Hashtable) props);
    } catch (FileNotFoundException fnfe) {
        handleError("Could not find file " + inFile.getAbsolutePath(), fnfe);
    } catch (IOException ioe) {
        handleError("Could not read file " + inFile.getAbsolutePath(), ioe);
    }
}

private void processPropertySets(Hashtable<String, String> allProps) {
    for (Object obj : propertySets) {
        PropertySet ps = (PropertySet) obj;
        allProps.putAll(ps.getProperties());
    }
}

private void writePropertiesToFile(Hashtable<String, String> allProps) throws BuildException {
    try (OutputStream os = createOutputStream()) {
        saveProperties(allProps, os);
        if (destfile == null) {
            log(os.toString(), Project.MSG_INFO);
        }
    } catch (IOException ioe) {
        handleError(ioe.getMessage(), ioe);
    }
}

private OutputStream createOutputStream() throws BuildException, IOException {
    if (destfile == null) {
        return new ByteArrayOutputStream();
    }

    validateOutputFile();
    return new FileOutputStream(destfile);
}

private void validateOutputFile() throws BuildException {
    if (destfile.exists() && destfile.isDirectory()) {
        handleError("destfile is a directory!");
    }

    if (destfile.exists() && !destfile.canWrite()) {
        handleError("Cannot write to the specified destfile!");
    }
}

private void handleError(String message) throws BuildException {
    handleError(message, null);
}

private void handleError(String message, Exception e) throws BuildException {
    if (failonerror) {
        throw new BuildException(message, e, getLocation());
    } else {
        log(message, e == null ? Project.MSG_ERR : Project.MSG_WARN);
    }
}