public void execute() throws BuildException {
    Resources savedPath = path;
    String savedPathSep = pathSep;
    String savedDirSep = dirSep;

    try {
        handleReference();
        validateSetup();

        String fromDirSep = determineFromDirSep();
        ResourceCollection resources = getResourceCollection();
        List<String> mappedElements = mapResources(resources);

        String result = buildResultString(mappedElements, fromDirSep);
        setProperty(result);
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

private String determineFromDirSep() {
    return onWindows ? "\\" : "/";
}

private ResourceCollection getResourceCollection() {
    return isPreserveDuplicates() ? path : new Union(path);
}

private List<String> mapResources(ResourceCollection resources) {
    FileNameMapper mapperImpl = (mapper == null) ? new IdentityMapper() : mapper.getImplementation();
    List<String> mappedElements = new ArrayList<>();

    for (Iterator<?> iter = resources.iterator(); iter.hasNext(); ) {
        String[] mapped = mapperImpl.mapFileName(String.valueOf(iter.next()));
        if (mapped != null) {
            mappedElements.addAll(Arrays.asList(mapped));
        }
    }

    return mappedElements;
}

private String buildResultString(List<String> mappedElements, String fromDirSep) {
    StringBuilder result = new StringBuilder();
    boolean first = true;

    for (String element : mappedElements) {
        String mappedElement = mapElement(element);

        if (!first) {
            result.append(pathSep);
        }
        first = false;

        result.append(convertSeparators(mappedElement, fromDirSep));
    }

    return result.toString();
}

private String convertSeparators(String element, String fromDirSep) {
    StringBuilder converted = new StringBuilder();
    StringTokenizer tokenizer = new StringTokenizer(element, fromDirSep, true);

    while (tokenizer.hasMoreTokens()) {
        String token = tokenizer.nextToken();
        converted.append(fromDirSep.equals(token) ? dirSep : token);
    }

    return converted.toString();
}

private void setProperty(String result) {
    if (setonempty || result.length() > 0) {
        if (property == null) {
            log(result);
        } else {
            log("Set property " + property + " = " + result, Project.MSG_VERBOSE);
            getProject().setNewProperty(property, result);
        }
    }
}

private void restoreOriginalState(Resources savedPath, String savedPathSep, String savedDirSep) {
    path = savedPath;
    pathSep = savedPathSep;
    dirSep = savedDirSep;
}