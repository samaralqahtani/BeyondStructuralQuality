public void execute() throws BuildException {
    ArrayList savedFilters = cloneReplaceFilters();
    Properties savedProperties = cloneProperties();

    try {
        setupPrimaryFilter();
        loadReplaceFilterResource();
        validateAttributesAndFilters();
        initializeCounters();

        processSourceFile();
        processDirectoryFiles();
        processResourceFiles();

        logSummary();
        handleNoReplacementsFailure();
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
    if (token != null) {
        Replacefilter firstFilter = createPrimaryfilter();
        firstFilter.setToken(normalizeLineSeparators(token.getText()));
        firstFilter.setValue(normalizeLineSeparators(value.getText()));
    }
}

private String normalizeLineSeparators(String input) {
    StringBuffer buffer = new StringBuffer(input);
    stringReplace(buffer, "\r\n", "\n");
    stringReplace(buffer, "\n", StringUtils.LINE_SEP);
    return buffer.toString();
}

private void loadReplaceFilterResource() throws BuildException {
    if (replaceFilterResource != null) {
        Properties props = getProperties(replaceFilterResource);
        for (Iterator e = props.keySet().iterator(); e.hasNext(); ) {
            String tok = e.next().toString();
            Replacefilter replaceFilter = createReplacefilter();
            replaceFilter.setToken(tok);
            replaceFilter.setValue(props.getProperty(tok));
        }
    }
}

private void validateAttributesAndFilters() throws BuildException {
    validateAttributes();
    if (propertyResource != null) {
        properties = getProperties(propertyResource);
    }
    validateReplacefilters();
}

private void initializeCounters() {
    fileCount = 0;
    replaceCount = 0;
}

private void processSourceFile() throws BuildException {
    if (sourceFile != null) {
        processFile(sourceFile);
    }
}

private void processDirectoryFiles() throws BuildException {
    if (dir != null) {
        DirectoryScanner ds = super.getDirectoryScanner(dir);
        String[] srcs = ds.getIncludedFiles();
        for (int i = 0; i < srcs.length; i++) {
            processFile(new File(dir, srcs[i]));
        }
    }
}

private void processResourceFiles() throws BuildException {
    if (resources != null) {
        for (Iterator i = resources.iterator(); i.hasNext(); ) {
            Resource resource = (Resource) i.next();
            FileProvider fp = (FileProvider) resource.as(FileProvider.class);
            if (fp != null) {
                processFile(fp.getFile());
            }
        }
    }
}

private void logSummary() {
    if (summary) {
        log("Replaced " + replaceCount + " occurrences in " + fileCount + " files.", Project.MSG_INFO);
    }
}

private void handleNoReplacementsFailure() throws BuildException {
    if (failOnNoReplacements && replaceCount == 0) {
        throw new BuildException("didn't replace anything");
    }
}

private void restoreOriginalState(ArrayList savedFilters, Properties savedProperties) {
    replacefilters = savedFilters;
    properties = savedProperties;
}