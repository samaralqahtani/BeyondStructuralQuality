public void execute() throws BuildException {
    Resources savedPath = path;
    String savedPathSep = pathSep;
    String savedDirSep = dirSep;

    try {
        handleReference();
        validateSetup();

        String fromDirSep = determineFromDirSep();
        StringBuffer result = new StringBuffer();

        ResourceCollection resources = getProcessedResources();
        List<String> mappedPaths = mapResources(resources);

        appendMappedPaths(result, mappedPaths, fromDirSep);

        setPropertyIfNotEmpty(result);
    } finally {
        restoreSavedState(savedPath, savedPathSep, savedDirSep);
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

private String determineFromDirSep() {
    return onWindows ? "\\" : "/";
}

private ResourceCollection getProcessedResources() {
    if (isPreserveDuplicates()) {
        return path;
    } else {
        Union union = new Union();
        union.add(path);
        return union;
    }
}

private List<String> mapResources(ResourceCollection resources) {
    List<String> mappedPaths = new ArrayList<>();
    FileNameMapper mapperImpl = (mapper == null) ? new IdentityMapper() : mapper.getImplementation();

    for (Iterator<?> iter = resources.iterator(); iter.hasNext(); ) {
        String[] mapped = mapperImpl.mapFileName(String.valueOf(iter.next()));
        if (mapped != null) {
            for (String map : mapped) {
                mappedPaths.add(map);
            }
        }
    }
    return mappedPaths;
}

private void appendMappedPaths(StringBuffer result, List<String> mappedPaths, String fromDirSep) {
    boolean first = true;

    for (String pathElement : mappedPaths) {
        String mappedElement = mapElement(pathElement);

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

private void setPropertyIfNotEmpty(StringBuffer result) {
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

private void restoreSavedState(Resources savedPath, String savedPathSep, String savedDirSep) {
    path = savedPath;
    pathSep = savedPathSep;
    dirSep = savedDirSep;
}