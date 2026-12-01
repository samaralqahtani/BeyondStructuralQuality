public void execute() throws BuildException {
    Resources savedPath = path;
    String savedPathSep = pathSep;
    String savedDirSep = dirSep;

    try {
        preparePath();
        validateSetup();
        
        String result = buildConvertedPath();
        
        if (setonempty || result.length() > 0) {
            setResultProperty(result);
        }
    } finally {
        restoreState(savedPath, savedPathSep, savedDirSep);
    }
}

private void preparePath() throws BuildException {
    if (isReference()) {
        Object referencedObject = refid.getReferencedObject(getProject());
        if (!(referencedObject instanceof ResourceCollection)) {
            throw new BuildException("refid '" + refid.getRefId()
                + "' does not refer to a resource collection.");
        }
        getPath().add((ResourceCollection) referencedObject);
    }
}

private String buildConvertedPath() throws BuildException {
    List mappedElements = getMappedElements();
    StringBuffer result = new StringBuffer();
    String fromDirSep = onWindows ? "\\" : "/";
    boolean first = true;

    for (Iterator iter = mappedElements.iterator(); iter.hasNext(); ) {
        String element = (String) iter.next();
        
        if (!first) {
            result.append(pathSep);
        }
        first = false;

        appendConvertedSeparators(result, element, fromDirSep);
    }
    
    return result.toString();
}

private List getMappedElements() throws BuildException {
    ResourceCollection resources = isPreserveDuplicates() ? (ResourceCollection) path : new Union(path);
    List result = new ArrayList();
    FileNameMapper mapperImpl = mapper == null ? new IdentityMapper() : mapper.getImplementation();
    
    for (Iterator iter = resources.iterator(); iter.hasNext(); ) {
        String[] mapped = mapperImpl.mapFileName(String.valueOf(iter.next()));
        for (int m = 0; mapped != null && m < mapped.length; ++m) {
            String mappedElement = mapElement(mapped[m]);
            result.add(mappedElement);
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

private void setResultProperty(String value) {
    if (property == null) {
        log(value);
    } else {
        log("Set property " + property + " = " + value, Project.MSG_VERBOSE);
        getProject().setNewProperty(property, value);
    }
}

private void restoreState(Resources savedPath, String savedPathSep, String savedDirSep) {
    path = savedPath;
    dirSep = savedDirSep;
    pathSep = savedPathSep;
}