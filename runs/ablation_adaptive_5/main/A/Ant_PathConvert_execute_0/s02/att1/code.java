public void execute() throws BuildException {
    Resources savedPath = path;
    String savedPathSep = pathSep;
    String savedDirSep = dirSep;

    try {
        addReferencedResources();
        validateSetup();

        String result = buildMappedPath();
        publishResult(result);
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
        throw new BuildException(
            "refid '" + refid.getRefId()
                + "' does not refer to a resource collection."
        );
    }

    getPath().add((ResourceCollection) referencedObject);
}

private String buildMappedPath() {
    ResourceCollection resources = isPreserveDuplicates()
        ? path
        : new Union(path);

    List<String> mappedElements = mapResources(resources);
    String sourceDirectorySeparator = onWindows ? "\\" : "/";

    StringBuilder result = new StringBuilder();
    for (String mappedElement : mappedElements) {
        appendPathSeparator(result);
        String element = mapElement(mappedElement);
        result.append(element.replace(sourceDirectorySeparator, dirSep));
    }

    return result.toString();
}

private List<String> mapResources(ResourceCollection resources) {
    FileNameMapper fileNameMapper = mapper == null
        ? new IdentityMapper()
        : mapper.getImplementation();

    List<String> mappedElements = new ArrayList<String>();
    for (Iterator<?> iterator = resources.iterator(); iterator.hasNext();) {
        addMappedElements(
            mappedElements,
            fileNameMapper.mapFileName(String.valueOf(iterator.next()))
        );
    }

    return mappedElements;
}

private void addMappedElements(List<String> target, String[] mappedElements) {
    if (mappedElements == null) {
        return;
    }

    for (String mappedElement : mappedElements) {
        target.add(mappedElement);
    }
}

private void appendPathSeparator(StringBuilder result) {
    if (result.length() > 0) {
        result.append(pathSep);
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