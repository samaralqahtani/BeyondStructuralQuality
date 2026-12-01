public void execute() throws BuildException {
    Resources savedPath = path;
    String savedPathSep = pathSep;
    String savedDirSep = dirSep;

    try {
        handleReference();
        validateSetup();
        
        String result = buildPathString();
        
        if (setonempty || result.length() > 0) {
            setResult(result);
        }
    } finally {
        restoreOriginalValues(savedPath, savedPathSep, savedDirSep);
    }
}

private void handleReference() {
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
    String fromDirSep = onWindows ? "\\" : "/";
    StringBuffer result = new StringBuffer();
    
    List mappedResources = getMappedResources();
    boolean first = true;
    
    for (Iterator iter = mappedResources.iterator(); iter.hasNext(); ) {
        String element = mapElement((String) iter.next());
        
        if (!first) {
            result.append(pathSep);
        }
        first = false;
        
        appendConvertedSeparators(result, element, fromDirSep);
    }
    
    return result.toString();
}

private List getMappedResources() {
    ResourceCollection resources = isPreserveDuplicates() ? (ResourceCollection) path : new Union(path);
    List result = new ArrayList();
    FileNameMapper mapperImpl = mapper == null ? new IdentityMapper() : mapper.getImplementation();
    
    for (Iterator iter = resources.iterator(); iter.hasNext(); ) {
        String[] mapped = mapperImpl.mapFileName(String.valueOf(iter.next()));
        if (mapped != null) {
            for (int m = 0; m < mapped.length; ++m) {
                result.add(mapped[m]);
            }
        }
    }
    
    return result;
}

private void appendConvertedSeparators(StringBuffer buffer, String element, String fromDirSep) {
    StringTokenizer tokenizer = new StringTokenizer(element, fromDirSep, true);
    while (tokenizer.hasMoreTokens()) {
        String token = tokenizer.nextToken();
        buffer.append(fromDirSep.equals(token) ? dirSep : token);
    }
}

private void setResult(String value) {
    if (property == null) {
        log(value);
    } else {
        log("Set property " + property + " = " + value, Project.MSG_VERBOSE);
        getProject().setNewProperty(property, value);
    }
}

private void restoreOriginalValues(Resources savedPath, String savedPathSep, String savedDirSep) {
    path = savedPath;
    dirSep = savedDirSep;
    pathSep = savedPathSep;
}