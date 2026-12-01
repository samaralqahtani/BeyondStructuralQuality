public void execute() throws BuildException {
    Resources savedPath = path;
    String savedPathSep = pathSep;
    String savedDirSep = dirSep;

    try {
        addReferencedResources();
        validateSetup();
        publishResult(buildMappedPath());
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
    FileNameMapper fileNameMapper = mapper == null
        ? new IdentityMapper()
        : mapper.getImplementation();

    String sourceDirectorySeparator = onWindows ? "\\" : "/";
    StringBuilder result = new StringBuilder();
    boolean first = true;

    for (Iterator<?> iterator = resources.iterator(); iterator.hasNext();) {
        String[] mappedNames =
            fileNameMapper.mapFileName(String.valueOf(iterator.next()));

        if (mappedNames == null) {
            continue;
        }

        for (String mappedName : mappedNames) {
            if (!first) {
                result.append(pathSep);
            }

            result.append(normalizeSeparators(
                mapElement(mappedName),
                sourceDirectorySeparator
            ));
            first = false;
        }
    }

    return result.toString();
}

private String normalizeSeparators(
    String value,
    String sourceDirectorySeparator
) {
    return value.replace(sourceDirectorySeparator.charAt(0), dirSep.charAt(0));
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