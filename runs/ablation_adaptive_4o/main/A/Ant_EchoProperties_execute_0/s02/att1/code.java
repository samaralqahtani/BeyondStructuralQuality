public void execute() throws BuildException {
    validateInput();

    Hashtable<String, String> allProps = loadProperties();

    try (OutputStream os = prepareOutputStream()) {
        saveProperties(allProps, os);
        if (os instanceof ByteArrayOutputStream) {
            log(os.toString(), Project.MSG_INFO);
        }
    } catch (IOException ioe) {
        handleError(ioe, "Error saving properties");
    }
}

private void validateInput() throws BuildException {
    if (prefix != null && regex != null) {
        throw new BuildException("Please specify either prefix or regex, but not both", getLocation());
    }
}

private Hashtable<String, String> loadProperties() throws BuildException {
    Hashtable<String, String> allProps = new Hashtable<>();

    if (inFile == null && propertySets.isEmpty()) {
        allProps.putAll(getProject().getProperties());
    } else {
        loadFromFile(allProps);
    }

    for (Object ps : propertySets) {
        allProps.putAll(((PropertySet) ps).getProperties());
    }

    return allProps;
}

private void loadFromFile(Hashtable<String, String> allProps) throws BuildException {
    if (inFile == null) return;

    validateFile(inFile, "srcfile");

    try (FileInputStream in = new FileInputStream(inFile)) {
        Properties props = new Properties();
        props.load(in);
        allProps.putAll((Hashtable) props);
    } catch (FileNotFoundException fnfe) {
        handleError(fnfe, "Could not find file " + inFile.getAbsolutePath());
    } catch (IOException ioe) {
        handleError(ioe, "Could not read file " + inFile.getAbsolutePath());
    }
}

private OutputStream prepareOutputStream() throws BuildException, IOException {
    if (destfile == null) {
        return new ByteArrayOutputStream();
    }

    validateFile(destfile, "destfile");

    return new FileOutputStream(destfile);
}

private void validateFile(File file, String fileType) throws BuildException {
    if (file.exists() && file.isDirectory()) {
        handleError(null, fileType + " is a directory!");
    }

    if (file.exists() && !file.canRead()) {
        handleError(null, "Cannot read from the specified " + fileType + "!");
    }

    if (file.exists() && !file.canWrite() && fileType.equals("destfile")) {
        handleError(null, "Cannot write to the specified " + fileType + "!");
    }
}

private void handleError(Exception e, String message) throws BuildException {
    if (failonerror) {
        throw new BuildException(message, e, getLocation());
    } else {
        log(message, e == null ? Project.MSG_ERR : Project.MSG_WARN);
    }
}