public void execute() throws BuildException {
    ArrayList savedFilters = cloneReplaceFilters();
    Properties savedProperties = cloneProperties();

    processTokenAndValue();

    try {
        processReplaceFilterResource();
        validateAttributes();
        setPropertiesFromResource();
        validateReplacefilters();
        resetCounts();

        processSourceFile();
        processDirectory();
        processResources();

        logSummary();
        checkReplacements();
    } finally {
        restoreFiltersAndProperties(savedFilters, savedProperties);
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
        firstFilter.setToken(processText(token));
        firstFilter.setValue(processText(value));
    }
}

private String processText(NestedString text) {
    StringBuffer textBuffer = new StringBuffer(text.getText());
    stringReplace(textBuffer, "\r\n", "\n");
    stringReplace(textBuffer, "\n", StringUtils.LINE_SEP);
    return textBuffer.toString();
}

private void processReplaceFilterResource() {
    if (replaceFilterResource != null) {
        Properties props = getProperties(replaceFilterResource);
        for (String tok : props.stringPropertyNames()) {
            Replacefilter replaceFilter = createReplacefilter();
            replaceFilter.setToken(tok);
            replaceFilter.setValue(props.getProperty(tok));
        }
    }
}

private void setPropertiesFromResource() {
    if (propertyResource != null) {
        properties = getProperties(propertyResource);
    }
}

private void resetCounts() {
    fileCount = 0;
    replaceCount = 0;
}

private void processSourceFile() {
    if (sourceFile != null) {
        processFile(sourceFile);
    }
}

private void processDirectory() {
    if (dir != null) {
        DirectoryScanner ds = super.getDirectoryScanner(dir);
        String[] srcs = ds.getIncludedFiles();
        for (String src : srcs) {
            File file = new File(dir, src);
            processFile(file);
        }
    }
}

private void processResources() {
    if (resources != null) {
        for (Resource resource : resources) {
            FileProvider fp = resource.as(FileProvider.class);
            processFile(fp.getFile());
        }
    }
}

private void logSummary() {
    if (summary) {
        log("Replaced " + replaceCount + " occurrences in " + fileCount + " files.", Project.MSG_INFO);
    }
}

private void checkReplacements() {
    if (failOnNoReplacements && replaceCount == 0) {
        throw new BuildException("didn't replace anything");
    }
}

private void restoreFiltersAndProperties(ArrayList savedFilters, Properties savedProperties) {
    replacefilters = savedFilters;
    properties = savedProperties;
}