public void execute() throws BuildException {
    ArrayList savedFilters = cloneReplaceFilters();
    Properties savedProperties = cloneProperties();

    try {
        setupPrimaryFilter();
        loadReplaceFiltersFromResource();
        validateAttributesAndResources();
        processFiles();
        logSummary();
        checkForNoReplacements();
    } finally {
        restoreOriginalState(savedFilters, savedProperties);
    }
}

private ArrayList cloneReplaceFilters() {
    return (ArrayList) replacefilters.clone();
}

private Properties cloneProperties() {
    return properties == null ? null : (Properties) properties.clone();
}

private void setupPrimaryFilter() {
    if (token == null) return;

    String processedValue = processLineSeparators(value.getText());
    String processedToken = processLineSeparators(token.getText());

    Replacefilter firstFilter = createPrimaryfilter();
    firstFilter.setToken(processedToken);
    firstFilter.setValue(processedValue);
}

private String processLineSeparators(String input) {
    StringBuffer buffer = new StringBuffer(input);
    stringReplace(buffer, "\r\n", "\n");
    stringReplace(buffer, "\n", StringUtils.LINE_SEP);
    return buffer.toString();
}

private void loadReplaceFiltersFromResource() throws BuildException {
    if (replaceFilterResource == null) return;

    Properties props = getProperties(replaceFilterResource);
    for (Object key : props.keySet()) {
        String token = key.toString();
        Replacefilter replaceFilter = createReplacefilter();
        replaceFilter.setToken(token);
        replaceFilter.setValue(props.getProperty(token));
    }
}

private void validateAttributesAndResources() throws BuildException {
    validateAttributes();
    if (propertyResource != null) {
        properties = getProperties(propertyResource);
    }
    validateReplacefilters();
}

private void processFiles() throws BuildException {
    fileCount = 0;
    replaceCount = 0;

    if (sourceFile != null) {
        processFile(sourceFile);
    }

    if (dir != null) {
        processDirectoryFiles();
    }

    if (resources != null) {
        processResourceFiles();
    }
}

private void processDirectoryFiles() throws BuildException {
    DirectoryScanner ds = super.getDirectoryScanner(dir);
    String[] srcs = ds.getIncludedFiles();

    for (String src : srcs) {
        File file = new File(dir, src);
        processFile(file);
    }
}

private void processResourceFiles() throws BuildException {
    for (Object resource : resources) {
        FileProvider fp = ((Resource) resource).as(FileProvider.class);
        processFile(fp.getFile());
    }
}

private void logSummary() {
    if (summary) {
        log("Replaced " + replaceCount + " occurrences in " + fileCount + " files.", Project.MSG_INFO);
    }
}

private void checkForNoReplacements() throws BuildException {
    if (failOnNoReplacements && replaceCount == 0) {
        throw new BuildException("didn't replace anything");
    }
}

private void restoreOriginalState(ArrayList savedFilters, Properties savedProperties) {
    replacefilters = savedFilters;
    properties = savedProperties;
}