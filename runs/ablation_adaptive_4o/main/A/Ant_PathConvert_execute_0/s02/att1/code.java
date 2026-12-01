public void execute() throws BuildException {
    Resources savedPath = path;
    String savedPathSep = pathSep;
    String savedDirSep = dirSep;

    try {
        handleReference();
        validateSetup();

        String fromDirSep = determineFromDirSeparator();
        StringBuffer result = new StringBuffer();

        ResourceCollection resources = getResourceCollection();
        List<String> mappedFiles = mapResources(resources);

        appendMappedFiles(result, mappedFiles, fromDirSep);

        setPropertyOrLogResult(result);
    } finally {
        restoreOriginalState(savedPath, savedPathSep, savedDirSep);
    }
}

private void handleReference() throws BuildException {
    if (isReference()) {
        Object refObject = refid.getReferencedObject(getProject());
        if (!(refObject instanceof ResourceCollection)) {
            throw new BuildException("refid '" + refid.getRefId() + "' does not refer to a resource collection.");
        }
        getPath().add((ResourceCollection) refObject);
    }
}

private String determineFromDirSeparator() {
    return onWindows ? "\\" : "/";
}

private ResourceCollection getResourceCollection() {
    return isPreserveDuplicates() ? (ResourceCollection) path : new Union(path);
}

private List<String> mapResources(ResourceCollection resources) {
    List<String> mappedFiles = new ArrayList<>();
    FileNameMapper mapperImpl = (mapper == null) ? new IdentityMapper() : mapper.getImplementation();

    for (Iterator<?> iter = resources.iterator(); iter.hasNext(); ) {
        String[] mapped = mapperImpl.mapFileName(String.valueOf(iter.next()));
        if (mapped != null) {
            mappedFiles.addAll(Arrays.asList(mapped));
        }
    }
    return mappedFiles;
}

private void appendMappedFiles(StringBuffer result, List<String> mappedFiles, String fromDirSep) {
    boolean first = true;

    for (String mappedFile : mappedFiles) {
        String mappedElement = mapElement(mappedFile);

        if (!first) {
            result.append(pathSep);
        }
        first = false;

        tokenizeAndAppend(result, mappedElement, fromDirSep);
    }
}

private void tokenizeAndAppend(StringBuffer result, String element, String fromDirSep) {
    StringTokenizer tokenizer = new StringTokenizer(element, fromDirSep, true);

    while (tokenizer.hasMoreTokens()) {
        String token = tokenizer.nextToken();
        result.append(fromDirSep.equals(token) ? dirSep : token);
    }
}

private void setPropertyOrLogResult(StringBuffer result) {
    if (setonempty || result.length() > 0) {
        String value = result.toString();
        if (property == null) {
            log(value);
        } else {
            log("Set property " + property + " = " + value, Project.MSG_VERBOSE);
            getProject().setNewProperty(property, value);
        }
    }
}

private void restoreOriginalState(Resources savedPath, String savedPathSep, String savedDirSep) {
    path = savedPath;
    pathSep = savedPathSep;
    dirSep = savedDirSep;
}