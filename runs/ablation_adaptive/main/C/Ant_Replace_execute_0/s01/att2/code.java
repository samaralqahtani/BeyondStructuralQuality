public void execute() throws BuildException {
    ArrayList savedFilters = cloneReplaceFilters();
    Properties savedProperties = cloneProperties();

    processToken();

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

private void processToken() {
    if (token != null) {
        String val = replaceLineSeparators(value.getText());
        String tok = replaceLineSeparators(token.getText());
        Replacefilter firstFilter = createPrimaryfilter();
        firstFilter.setToken(tok);
        firstFilter.setValue(val);
    }
}

private String replaceLineSeparators(String text) {
    StringBuffer buffer = new StringBuffer(text);
    stringReplace(buffer, "\r\n", "\n");
    stringReplace(buffer, "\n", StringUtils.LINE_SEP);
    return buffer.toString();
}

private void processReplaceFilterResource() throws BuildException {
    if (replaceFilterResource != null) {
        Properties props = getProperties(replaceFilterResource);
        for (Iterator it = props.keySet().iterator(); it.hasNext();) {
            String tok = it.next().toString();
            Replacefilter replaceFilter = createReplacefilter();
            replaceFilter.setToken(tok);
            replaceFilter.setValue(props.getProperty(tok));
        }
    }
}

private void setPropertiesFromResource() throws BuildException {
    if (propertyResource != null) {
        properties = getProperties(propertyResource);
    }
}

private void resetCounts() {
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
        for (int i = 0; i < srcs.length; i++) {
            File file = new File(dir, srcs[i]);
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

private void restoreFiltersAndProperties(ArrayList savedFilters, Properties savedProperties) {
    replacefilters = savedFilters;
    properties = savedProperties;
}