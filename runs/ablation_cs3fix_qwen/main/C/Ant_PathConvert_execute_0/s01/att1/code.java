public void execute() throws BuildException {
    Resources savedPath = path;
    String savedPathSep = pathSep;
    String savedDirSep = dirSep;

    try {
        prepareExecution();
        validateSetup();
        
        List mappedElements = getMappedElements();
        String result = buildResultString(mappedElements);
        
        setResultProperty(result);
    } finally {
        restoreState(savedPath, savedPathSep, savedDirSep);
    }
}

private void prepareExecution() throws BuildException {
    if (isReference()) {
        resolveReference();
    }
}

private void resolveReference() throws BuildException {
    Object o = refid.getReferencedObject(getProject());
    if (!(o instanceof ResourceCollection)) {
        throw new BuildException("refid '" + refid.getRefId()
            + "' does not refer to a resource collection.");
    }
    getPath().add((ResourceCollection) o);
}

private List getMappedElements() {
    ResourceCollection resources = isPreserveDuplicates() ? (ResourceCollection) path : new Union(path);
    List result = new ArrayList();
    FileNameMapper mapperImpl = mapper == null ? new IdentityMapper() : mapper.getImplementation();
    
    for (Iterator iter = resources.iterator(); iter.hasNext(); ) {
        String[] mapped = mapperImpl.mapFileName(String.valueOf(iter.next()));
        for (int m = 0; mapped != null && m < mapped.length; ++m) {
            result.add(mapped[m]);
        }
    }
    
    return result;
}

private String buildResultString(List mappedElements) {
    StringBuffer rslt = new StringBuffer();
    String fromDirSep = onWindows ? "\\" : "/";
    boolean first = true;
    
    for (Iterator mappedIter = mappedElements.iterator(); mappedIter.hasNext(); ) {
        String elem = mapElement((String) mappedIter.next());
        
        if (!first) {
            rslt.append(pathSep);
        }
        first = false;
        
        StringTokenizer stDirectory = new StringTokenizer(elem, fromDirSep, true);
        while (stDirectory.hasMoreTokens()) {
            String token = stDirectory.nextToken();
            rslt.append(fromDirSep.equals(token) ? dirSep : token);
        }
    }
    
    return rslt.toString();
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

private void restoreState(Resources savedPath, String savedPathSep, String savedDirSep) {
    path = savedPath;
    dirSep = savedDirSep;
    pathSep = savedPathSep;
}