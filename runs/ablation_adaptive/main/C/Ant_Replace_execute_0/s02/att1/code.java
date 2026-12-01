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
        StringBuffer val = new StringBuffer(value.getText());
        stringReplace(val, "\r\n", "\n");
        stringReplace(val, "\n", StringUtils.LINE_SEP);
        StringBuffer tok = new StringBuffer(token.getText());
        stringReplace(tok, "\r\n", "\n");
        stringReplace(tok, "\n", StringUtils.LINE_SEP);
        Replacefilter firstFilter = createPrimaryfilter();
        firstFilter.setToken(tok.toString());
        firstFilter.setValue(val.toString());
    }
}

private void processReplaceFilterResource() throws BuildException {
    if (replaceFilterResource != null) {
        Properties props = getProperties(replaceFilterResource);
        for (Object key : props.keySet()) {
            String tok = key.toString();
            Replacefilter replaceFilter = createReplacefilter();
            replaceFilter.setToken(tok);
            replaceFilter.setValue(props.getProperty(tok));
        }
    }
}

private void processPropertyResource() throws BuildException {
    if (propertyResource != null) {
        properties = getProperties(propertyResource);
    }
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