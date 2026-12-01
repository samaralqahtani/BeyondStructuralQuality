public void execute() throws BuildException {
    Resources savedPath = path;
    String savedPathSep = pathSep;
    String savedDirSep = dirSep;

    try {
        addReferencedResources();
        validateSetup();

        String fromDirSep = onWindows ? "\\" : "/";
        List mappedElements = getMappedElements();
        String value = buildConvertedPath(mappedElements, fromDirSep);

        publishResult(value);
    } finally {
        path = savedPath;
        pathSep = savedPathSep;
        dirSep = savedDirSep;
    }
}

private void addReferencedResources() {
    if (!isReference()) {
        return;
    }

    Object referencedObject = refid.getReferencedObject(getProject());
    if (!(referencedObject instanceof ResourceCollection)) {
        throw new BuildException("refid '" + refid.getRefId()
            + "' does not refer to a resource collection.");
    }

    getPath().add((ResourceCollection) referencedObject);
}

private List getMappedElements() {
    ResourceCollection resources = getResourcesToMap();
    FileNameMapper mapperImpl = getMapperImplementation();
    List mappedElements = new ArrayList();

    for (Iterator iter = resources.iterator(); iter.hasNext();) {
        addMappedElements(
            mappedElements,
            mapperImpl.mapFileName(String.valueOf(iter.next())));
    }

    return mappedElements;
}

private ResourceCollection getResourcesToMap() {
    if (isPreserveDuplicates()) {
        return path;
    }
    return new Union(path);
}

private FileNameMapper getMapperImplementation() {
    if (mapper == null) {
        return new IdentityMapper();
    }
    return mapper.getImplementation();
}

private void addMappedElements(List elements, String[] mapped) {
    if (mapped == null) {
        return;
    }

    for (int i = 0; i < mapped.length; i++) {
        elements.add(mapped[i]);
    }
}

private String buildConvertedPath(List mappedElements, String fromDirSep) {
    StringBuffer result = new StringBuffer();

    for (Iterator iter = mappedElements.iterator(); iter.hasNext();) {
        if (result.length() > 0) {
            result.append(pathSep);
        }

        String element = mapElement((String) iter.next());
        appendConvertedElement(result, element, fromDirSep);
    }

    return result.toString();
}

private void appendConvertedElement(StringBuffer result, String element,
                                    String fromDirSep) {
    StringTokenizer tokens = new StringTokenizer(element, fromDirSep, true);

    while (tokens.hasMoreTokens()) {
        String token = tokens.nextToken();
        if (fromDirSep.equals(token)) {
            result.append(dirSep);
        } else {
            result.append(token);
        }
    }
}

private void publishResult(String value) {
    if (!setonempty && value.length() == 0) {
        return;
    }

    if (property == null) {
        log(value);
        return;
    }

    log("Set property " + property + " = " + value, Project.MSG_VERBOSE);
    getProject().setNewProperty(property, value);
}