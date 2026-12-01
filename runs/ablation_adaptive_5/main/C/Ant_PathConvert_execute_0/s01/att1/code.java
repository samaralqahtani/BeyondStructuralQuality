public void execute() throws BuildException {
    Resources savedPath = path;
    String savedPathSep = pathSep;
    String savedDirSep = dirSep;

    try {
        addReferencedResources();
        validateSetup();

        String fromDirSep = onWindows ? "\\" : "/";
        List mappedElements = getMappedElements();
        String result = convertElements(mappedElements, fromDirSep);

        publishResult(result);
    } finally {
        path = savedPath;
        pathSep = savedPathSep;
        dirSep = savedDirSep;
    }
}

private void addReferencedResources() throws BuildException {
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
    ResourceCollection resources = getResourcesToConvert();
    FileNameMapper mapperImpl = getMapperImplementation();
    List mappedElements = new ArrayList();

    for (Iterator iter = resources.iterator(); iter.hasNext();) {
        addMappedElements(
            mappedElements,
            mapperImpl.mapFileName(String.valueOf(iter.next())));
    }

    return mappedElements;
}

private ResourceCollection getResourcesToConvert() {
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

private String convertElements(List elements, String fromDirSep) {
    StringBuffer result = new StringBuffer();

    for (Iterator iter = elements.iterator(); iter.hasNext();) {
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
        result.append(fromDirSep.equals(token) ? dirSep : token);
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