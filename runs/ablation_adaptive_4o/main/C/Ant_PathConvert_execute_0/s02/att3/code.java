public void execute() throws BuildException {
    Resources savedPath = path;
    String savedPathSep = pathSep;
    String savedDirSep = dirSep;

    try {
        if (isReference()) {
            resolveReference();
        }
        validateSetup();

        String fromDirSep = determineSourceDirSeparator();
        StringBuffer result = new StringBuffer();

        ResourceCollection resources = getResourceCollection();
        List<String> mappedPaths = mapResources(resources);

        appendMappedPaths(result, mappedPaths, fromDirSep);

        setPropertyOrLogResult(result);
    } finally {
        restoreOriginalState(savedPath, savedPathSep, savedDirSep);
    }
}

private void resolveReference() throws BuildException {
    Object referencedObject = refid.getReferencedObject(getProject());
    if (!(referencedObject instanceof ResourceCollection)) {
        throw new BuildException("refid '" + refid.getRefId() + "' does not refer to a resource collection.");
    }
    getPath().add((ResourceCollection) referencedObject);
}

private String determineSourceDirSeparator() {
    return onWindows ? "\\" : "/";
}

private ResourceCollection getResourceCollection() {
    if (isPreserveDuplicates()) {
        return path;
    }
    Union union = new Union();
    union.add(path);
    return union;
}

private List<String> mapResources(ResourceCollection resources) {
    FileNameMapper mapperImpl = (mapper == null) ? new IdentityMapper() : mapper.getImplementation();
    List<String> mappedPaths = new ArrayList<>();
    for (Iterator<?> iter = resources.iterator(); iter.hasNext(); ) {
        String[] mapped = mapperImpl.mapFileName(String.valueOf(iter.next()));
        if (mapped != null) {
            for (String path : mapped) {
                mappedPaths.add(path);
            }
        }
    }
    return mappedPaths;
}

private void appendMappedPaths(StringBuffer result, List<String> mappedPaths, String fromDirSep) {
    boolean first = true;
    for (String path : mappedPaths) {
        String element = mapElement(path);
        if (!first) {
            result.append(pathSep);
        }
        first = false;
        convertPathSeparators(result, element, fromDirSep);
    }
}

private void convertPathSeparators(StringBuffer result, String element, String fromDirSep) {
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