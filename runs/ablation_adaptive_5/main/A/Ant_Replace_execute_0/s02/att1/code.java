public void execute() throws BuildException {
    ArrayList savedFilters = (ArrayList) replacefilters.clone();
    Properties savedProperties =
        properties == null ? null : (Properties) properties.clone();

    try {
        configurePrimaryFilter();
        loadReplaceFilters();
        validateAttributes();
        loadProperties();
        validateReplacefilters();
        resetCounters();

        processConfiguredFiles();
        logSummary();
        verifyReplacements();
    } finally {
        replacefilters = savedFilters;
        properties = savedProperties;
    }
}

private void configurePrimaryFilter() {
    if (token == null) {
        return;
    }

    Replacefilter primaryFilter = createPrimaryfilter();
    primaryFilter.setToken(normalizeLineSeparators(token.getText()));
    primaryFilter.setValue(normalizeLineSeparators(value.getText()));
}

private String normalizeLineSeparators(String text) {
    StringBuffer normalized = new StringBuffer(text);
    stringReplace(normalized, "\r\n", "\n");
    stringReplace(normalized, "\n", StringUtils.LINE_SEP);
    return normalized.toString();
}

private void loadReplaceFilters() throws BuildException {
    if (replaceFilterResource == null) {
        return;
    }

    Properties filters = getProperties(replaceFilterResource);
    for (Iterator iterator = filters.keySet().iterator(); iterator.hasNext();) {
        String filterToken = iterator.next().toString();
        Replacefilter replaceFilter = createReplacefilter();
        replaceFilter.setToken(filterToken);
        replaceFilter.setValue(filters.getProperty(filterToken));
    }
}

private void loadProperties() throws BuildException {
    if (propertyResource != null) {
        properties = getProperties(propertyResource);
    }
}

private void resetCounters() {
    fileCount = 0;
    replaceCount = 0;
}

private void processConfiguredFiles() throws BuildException {
    processSourceFile();
    processDirectory();
    processResources();
}

private void processSourceFile() throws BuildException {
    if (sourceFile != null) {
        processFile(sourceFile);
    }
}

private void processDirectory() throws BuildException {
    if (dir == null) {
        return;
    }

    DirectoryScanner scanner = super.getDirectoryScanner(dir);
    String[] includedFiles = scanner.getIncludedFiles();

    for (int i = 0; i < includedFiles.length; i++) {
        processFile(new File(dir, includedFiles[i]));
    }
}

private void processResources() throws BuildException {
    if (resources == null) {
        return;
    }

    for (Iterator iterator = resources.iterator(); iterator.hasNext();) {
        Resource resource = (Resource) iterator.next();
        FileProvider fileProvider =
            (FileProvider) resource.as(FileProvider.class);
        processFile(fileProvider.getFile());
    }
}

private void logSummary() {
    if (summary) {
        log(
            "Replaced " + replaceCount + " occurrences in "
                + fileCount + " files.",
            Project.MSG_INFO
        );
    }
}

private void verifyReplacements() throws BuildException {
    if (failOnNoReplacements && replaceCount == 0) {
        throw new BuildException("didn't replace anything");
    }
}