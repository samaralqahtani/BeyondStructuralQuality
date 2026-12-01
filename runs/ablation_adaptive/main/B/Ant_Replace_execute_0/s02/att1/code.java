public void execute() throws BuildException {
    ArrayList savedFilters = cloneReplaceFilters();
    Properties savedProperties = cloneProperties();

    processTokenAndValue();

    try {
        processReplaceFilterResource();
        validateAttributes();
        setPropertiesFromResource();
        validateReplacefilters();
        resetCounters();

        processSourceFile();
        processDirectory();
        processResources();

        logSummary();
        checkReplacements();
    } finally {
        restoreSavedFiltersAndProperties(savedFilters, savedProperties);
    }
}

private ArrayList cloneReplaceFilters() {
    return (ArrayList) replacefilters.clone();
}

private Properties cloneProperties() {
    return properties == null ? null : (Properties) properties.clone();
}

private void processTokenAndValue() {
    if (token != null) {
        Replacefilter firstFilter = createPrimaryfilter();
        firstFilter.setToken(processString(token.getText()));
        firstFilter.setValue(processString(value.getText()));
    }
}

private String processString(String text) {
    StringBuffer str = new StringBuffer(text);
    stringReplace(str, "\r\n", "\n");
    stringReplace(str, "\n", StringUtils.LINE_SEP);
    return str.toString();
}

private void processReplaceFilterResource() throws BuildException {
    if (replaceFilterResource != null) {
        Properties props = getProperties(replaceFilterResource);
        for (Object key : props.keySet()) {
            String token = key.toString();
            Replacefilter replaceFilter = createReplacefilter();
            replaceFilter.setToken(token);
            replaceFilter.setValue(props.getProperty(token));
        }
    }
}

private void setPropertiesFromResource() throws BuildException {
    if (propertyResource != null) {
        properties = getProperties(propertyResource);
    }
}

private void resetCounters() {
    fileCount = 0;
    replaceCount = 0;
}

private void processSourceFile() throws BuildException {
    if (sourceFile != null) {
        processFile(sourceFile);
    }
}

private void processDirectory() throws BuildException {
    if (dir != null) {
        DirectoryScanner ds = super.getDirectoryScanner(dir);
        String[] srcs = ds.getIncludedFiles();
        for (String src : srcs) {
            File file = new File(dir, src);
            processFile(file);
        }
    }
}

private void processResources() throws BuildException {
    if (resources != null) {
        for (Iterator i = resources.iterator(); i.hasNext(); ) {
            FileProvider fp = (FileProvider) ((Resource) i.next()).as(FileProvider.class);
            processFile(fp.getFile());
        }
    }
}

private void logSummary() {
    if (summary) {
        log("Replaced " + replaceCount + " occurrences in " + fileCount + " files.", Project.MSG_INFO);
    }
}

private void checkReplacements() throws BuildException {
    if (failOnNoReplacements && replaceCount == 0) {
        throw new BuildException("didn't replace anything");
    }
}

private void restoreSavedFiltersAndProperties(ArrayList savedFilters, Properties savedProperties) {
    replacefilters = savedFilters;
    properties = savedProperties;
}