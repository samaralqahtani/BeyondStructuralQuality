public void execute() throws BuildException {
    Resources savedPath = path;
    String savedPathSep = pathSep;
    String savedDirSep = dirSep;

    try {
        addReferencedResources();
        validateSetup();

        ResourceCollection resources = getResourcesToConvert();
        List mappedElements = mapResources(resources);
        String value = convertElements(mappedElements);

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

private ResourceCollection getResourcesToConvert() {
    if (isPreserveDuplicates()) {
        return path;
    }
    return new Union(path);
}

private List mapResources(ResourceCollection resources) {
    List mappedElements = new ArrayList();
    FileNameMapper mapperImpl = getMapperImplementation();

    for (Iterator iterator = resources.iterator(); iterator.hasNext();) {
        String resource = String.valueOf(iterator.next());
        addMappedElements(mappedElements, mapperImpl.mapFileName(resource));
    }

    return mappedElements;
}

private FileNameMapper getMapperImplementation() {
    if (mapper == null) {
        return new IdentityMapper();
    }
    return mapper.getImplementation();
}

private void addMappedElements(List elements, String[] mappedElements) {
    if (mappedElements == null) {
        return;
    }

    for (int i = 0; i < mappedElements.length; i++) {
        elements.add(mappedElements[i]);
    }
}

private String convertElements(List elements) {
    StringBuffer result = new StringBuffer();
    String sourceDirSep = onWindows ? "\\" : "/";
    boolean first = true;

    for (Iterator iterator = elements.iterator(); iterator.hasNext();) {
        if (!first) {
            result.append(pathSep);
        }

        String element = mapElement((String) iterator.next());
        appendConvertedElement(result, element, sourceDirSep);
        first = false;
    }

    return result.toString();
}

private void appendConvertedElement(StringBuffer result, String element,
                                    String sourceDirSep) {
    StringTokenizer tokens = new StringTokenizer(element, sourceDirSep, true);

    while (tokens.hasMoreTokens()) {
        String token = tokens.nextToken();
        if (sourceDirSep.equals(token)) {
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