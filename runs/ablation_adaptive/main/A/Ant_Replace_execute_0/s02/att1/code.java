public void execute() throws BuildException {
    ArrayList savedFilters = (ArrayList) replacefilters.clone();
    Properties savedProperties = properties == null ? null : (Properties) properties.clone();

    processToken();

    try {
        processReplaceFilterResource();
        validateAttributes();
        processPropertyResource();
        validateReplacefilters();

        fileCount = 0;
        replaceCount = 0;

        processSourceFile();
        processDirectory();
        processResources();

        logSummary();
        checkReplacements();
    } finally {
        replacefilters = savedFilters;
        properties = savedProperties;
    }
}

private void processToken() {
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

private void processReplaceFilterResource() {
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

private void processPropertyResource() {
    if (propertyResource != null) {
        properties = getProperties(propertyResource);
    }
}

private void processSourceFile() {
    if (sourceFile != null) {
        processFile(sourceFile);
    }
}

private void processDirectory() {
    if (dir != null) {
        DirectoryScanner ds = super.getDirectoryScanner(dir);
        for (String src : ds.getIncludedFiles()) {
            File file = new File(dir, src);
            processFile(file);
        }
    }
}

private void processResources() {
    if (resources != null) {
        for (Object resource : resources) {
            FileProvider fp = (FileProvider) ((Resource) resource).as(FileProvider.class);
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