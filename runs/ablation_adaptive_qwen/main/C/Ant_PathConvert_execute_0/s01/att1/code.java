public void execute() throws BuildException {
    Resources savedPath = path;
    String savedPathSep = pathSep; // may be altered in validateSetup
    String savedDirSep = dirSep; // may be altered in validateSetup

    try {
        preparePathCollection();
        validateSetup();
        
        String fromDirSep = onWindows ? "\\" : "/";
        StringBuffer result = new StringBuffer();
        
        List mappedElements = getMappedElements();
        appendMappedElements(mappedElements, result, fromDirSep);
        
        setResultProperty(result);
    } finally {
        restoreState(savedPath, savedPathSep, savedDirSep);
    }
}

private void preparePathCollection() throws BuildException {
    if (isReference()) {
        Object o = refid.getReferencedObject(getProject());
        if (!(o instanceof ResourceCollection)) {
            throw new BuildException("refid '" + refid.getRefId()
                + "' does not refer to a resource collection.");
        }
        getPath().add((ResourceCollection) o);
    }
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

private void appendMappedElements(List mappedElements, StringBuffer result, String fromDirSep) {
    boolean first = true;
    for (Iterator mappedIter = mappedElements.iterator(); mappedIter.hasNext(); ) {
        String elem = mapElement((String) mappedIter.next());
        
        if (!first) {
            result.append(pathSep);
        }
        first = false;

        StringTokenizer stDirectory = new StringTokenizer(elem, fromDirSep, true);
        while (stDirectory.hasMoreTokens()) {
            String token = stDirectory.nextToken();
            result.append(fromDirSep.equals(token) ? dirSep : token);
        }
    }
}

private void setResultProperty(StringBuffer result) {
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

private void restoreState(Resources savedPath, String savedPathSep, String savedDirSep) {
    path = savedPath;
    dirSep = savedDirSep;
    pathSep = savedPathSep;
}