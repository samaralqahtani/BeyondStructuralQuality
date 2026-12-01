public void execute() throws BuildException {
    Resources savedPath = path;
    String savedPathSep = pathSep;
    String savedDirSep = dirSep;

    try {
        prepareResources();
        validateSetup();
        
        String result = buildPathString();
        
        setResultProperty(result);
    } finally {
        restoreOriginalValues(savedPath, savedPathSep, savedDirSep);
    }
}

private void prepareResources() {
    if (isReference()) {
        Object referencedObject = refid.getReferencedObject(getProject());
        if (!(referencedObject instanceof ResourceCollection)) {
            throw new BuildException("refid '" + refid.getRefId()
                + "' does not refer to a resource collection.");
        }
        getPath().add((ResourceCollection) referencedObject);
    }
}

private String buildPathString() {
    List<String> mappedFiles = getMappedFiles();
    return convertPathsToString(mappedFiles);
}

private List<String> getMappedFiles() {
    ResourceCollection resources = isPreserveDuplicates() ? (ResourceCollection) path : new Union(path);
    FileNameMapper mapperImpl = mapper == null ? new IdentityMapper() : mapper.getImplementation();
    
    List<String> result = new ArrayList<>();
    for (Iterator iter = resources.iterator(); iter.hasNext(); ) {
        String[] mapped = mapperImpl.mapFileName(String.valueOf(iter.next()));
        if (mapped != null) {
            for (String fileName : mapped) {
                result.add(fileName);
            }
        }
    }
    return result;
}

private String convertPathsToString(List<String> files) {
    StringBuilder result = new StringBuilder();
    String fromDirSep = onWindows ? "\\" : "/";
    boolean first = true;

    for (String file : files) {
        String mappedElement = mapElement(file);
        
        if (!first) {
            result.append(pathSep);
        }
        first = false;

        StringTokenizer tokenizer = new StringTokenizer(mappedElement, fromDirSep, true);
        while (tokenizer.hasMoreTokens()) {
            String token = tokenizer.nextToken();
            result.append(fromDirSep.equals(token) ? dirSep : token);
        }
    }
    
    return result.toString();
}

private void setResultProperty(String value) {
    if (setonempty || value.length() > 0) {
        if (property == null) {
            log(value);
        } else {
            log("Set property " + property + " = " + value, Project.MSG_VERBOSE);
            getProject().setNewProperty(property, value);
        }
    }
}

private void restoreOriginalValues(Resources savedPath, String savedPathSep, String savedDirSep) {
    path = savedPath;
    dirSep = savedDirSep;
    pathSep = savedPathSep;
}