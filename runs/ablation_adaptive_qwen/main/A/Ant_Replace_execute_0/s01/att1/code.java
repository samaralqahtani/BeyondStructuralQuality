public void execute() throws BuildException {
    ArrayList savedFilters = (ArrayList) replacefilters.clone();
    Properties savedProperties = properties == null ? null : (Properties) properties.clone();

    try {
        setupPrimaryFilter();
        loadReplaceFiltersFromResource();
        validateAttributes();
        loadPropertiesFromResource();
        validateReplacefilters();
        
        initializeCounters();
        processSourceFile();
        processDirectoryFiles();
        processResourceFiles();
        logSummary();
        checkReplacementFailure();
    } finally {
        restoreState(savedFilters, savedProperties);
    }
}

private void setupPrimaryFilter() {
    if (token != null) {
        String processedValue = prepareTextForComparison(value.getText());
        String processedToken = prepareTextForComparison(token.getText());
        
        Replacefilter firstFilter = createPrimaryfilter();
        firstFilter.setToken(processedToken);
        firstFilter.setValue(processedValue);
    }
}

private String prepareTextForComparison(String text) {
    StringBuffer buffer = new StringBuffer(text);
    stringReplace(buffer, "\r\n", "\n");
    stringReplace(buffer, "\n", StringUtils.LINE_SEP);
    return buffer.toString();
}

private void loadReplaceFiltersFromResource() {
    if (replaceFilterResource != null) {
        Properties props = getProperties(replaceFilterResource);
        Iterator e = props.keySet().iterator();
        while (e.hasNext()) {
            String tok = e.next().toString();
            Replacefilter replaceFilter = createReplacefilter();
            replaceFilter.setToken(tok);
            replaceFilter.setValue(props.getProperty(tok));
        }
    }
}

private void loadPropertiesFromResource() {
    if (propertyResource != null) {
        properties = getProperties(propertyResource);
    }
}

private void initializeCounters() {
    fileCount = 0;
    replaceCount = 0;
}

private void processSourceFile() {
    if (sourceFile != null) {
        processFile(sourceFile);
    }
}

private void processDirectoryFiles() {
    if (dir != null) {
        DirectoryScanner ds = super.getDirectoryScanner(dir);
        String[] srcs = ds.getIncludedFiles();

        for (int i = 0; i < srcs.length; i++) {
            File file = new File(dir, srcs[i]);
            processFile(file);
        }
    }
}

private void processResourceFiles() {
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

private void checkReplacementFailure() {
    if (failOnNoReplacements && replaceCount == 0) {
        throw new BuildException("didn't replace anything");
    }
}

private void restoreState(ArrayList savedFilters, Properties savedProperties) {
    replacefilters = savedFilters;
    properties = savedProperties;
}