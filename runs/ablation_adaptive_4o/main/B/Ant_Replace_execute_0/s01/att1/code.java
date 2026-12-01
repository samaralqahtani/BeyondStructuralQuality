public void execute() throws BuildException {
    backupState();
    try {
        setupPrimaryFilter();
        loadReplaceFiltersFromResource();
        validateAttributes();
        loadPropertiesFromResource();
        validateReplacefilters();
        resetCounters();
        processSourceFile();
        processDirectoryFiles();
        processResourceFiles();
        logSummary();
        checkForNoReplacements();
    } finally {
        restoreState();
    }
}

private void backupState() {
    replacefilters = (ArrayList) replacefilters.clone();
    properties = properties == null ? null : (Properties) properties.clone();
}

private void setupPrimaryFilter() {
    if (token != null) {
        Replacefilter firstFilter = createPrimaryfilter();
        firstFilter.setToken(normalizeLineSeparators(token.getText()));
        firstFilter.setValue(normalizeLineSeparators(value.getText()));
    }
}

private String normalizeLineSeparators(String text) {
    StringBuffer buffer = new StringBuffer(text);
    stringReplace(buffer, "\r\n", "\n");
    stringReplace(buffer, "\n", StringUtils.LINE_SEP);
    return buffer.toString();
}

private void loadReplaceFiltersFromResource() throws BuildException {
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

private void loadPropertiesFromResource() throws BuildException {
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

private void processDirectoryFiles() throws BuildException {
    if (dir != null) {
        DirectoryScanner ds = super.getDirectoryScanner(dir);
        for (String src : ds.getIncludedFiles()) {
            processFile(new File(dir, src));
        }
    }
}

private void processResourceFiles() throws BuildException {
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

private void checkForNoReplacements() throws BuildException {
    if (failOnNoReplacements && replaceCount == 0) {
        throw new BuildException("didn't replace anything");
    }
}

private void restoreState() {
    replacefilters = (ArrayList) replacefilters.clone();
    properties = properties == null ? null : (Properties) properties.clone();
}