public void execute() throws BuildException {
    Resources savedPath = path;
    String savedPathSep = pathSep;
    String savedDirSep = dirSep;

    try {
        handleReference();
        validateSetup();

        String fromDirSep = determineSourceDirSeparator();
        StringBuffer result = new StringBuffer();

        ResourceCollection resources = getResources();
        List<String> mappedElements = mapResources(resources);

        appendMappedElements(result, mappedElements, fromDirSep);

        setPropertyOrLogResult(result);
    } finally {
        restoreOriginalState(savedPath, savedPathSep, savedDirSep);
    }
}

private void handleReference() throws BuildException {
    if (isReference()) {
        Object referencedObject = refid.getReferencedObject(getProject());
        if (!(referencedObject instanceof ResourceCollection)) {
            throw new BuildException("refid '" + refid.getRefId() + "' does not refer to a resource collection.");
        }
        getPath().add((ResourceCollection) referencedObject);
    }
}

private String determineSourceDirSeparator() {
    return onWindows ? "\\" : "/";
}

private ResourceCollection getResources() {
    return isPreserveDuplicates() ? path : new Union(path);
}

private List<String> mapResources(ResourceCollection resources) {
    List<String> mappedElements = new ArrayList<>();
    FileNameMapper mapperImpl = (mapper == null) ? new IdentityMapper() : mapper.getImplementation();

    for (Iterator<?> iter = resources.iterator(); iter.hasNext(); ) {
        String[] mapped = mapperImpl.mapFileName(String.valueOf(iter.next()));
        if (mapped != null) {
            for (String map : mapped) {
                mappedElements.add(map);
            }
        }
    }
    return mappedElements;
}

private void appendMappedElements(StringBuffer result, List<String> mappedElements, String fromDirSep) {
    boolean first = true;

    for (String element : mappedElements) {
        String mappedElement = mapElement(element);

        if (!first) {
            result.append(pathSep);
        }
        first = false;

        convertSeparators(result, mappedElement, fromDirSep);
    }
}

private void convertSeparators(StringBuffer result, String element, String fromDirSep) {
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