public void execute() throws BuildException {
    ArrayList savedFilters = (ArrayList) replacefilters.clone();
    Properties savedProperties = properties == null
        ? null : (Properties) properties.clone();

    try {
        configurePrimaryFilter();
        configureResourceFilters();

        validateAttributes();
        loadPropertyResource();
        validateReplacefilters();

        resetCounters();
        processConfiguredFiles();
        reportResults();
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

private void configureResourceFilters() throws BuildException {
    if (replaceFilterResource == null) {
        return;
    }

    Properties resourceProperties = getProperties(replaceFilterResource);
    Iterator tokens = resourceProperties.keySet().iterator();

    while (tokens.hasNext()) {
        String filterToken = tokens.next().toString();
        Replacefilter filter = createReplacefilter();
        filter.setToken(filterToken);
        filter.setValue(resourceProperties.getProperty(filterToken));
    }
}

private void loadPropertyResource() throws BuildException {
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

    Iterator iterator = resources.iterator();
    while (iterator.hasNext()) {
        Resource resource = (Resource) iterator.next();
        FileProvider provider =
            (FileProvider) resource.as(FileProvider.class);
        processFile(provider.getFile());
    }
}

private void reportResults() throws BuildException {
    if (summary) {
        log("Replaced " + replaceCount + " occurrences in "
            + fileCount + " files.", Project.MSG_INFO);
    }

    if (failOnNoReplacements && replaceCount == 0) {
        throw new BuildException("didn't replace anything");
    }
}