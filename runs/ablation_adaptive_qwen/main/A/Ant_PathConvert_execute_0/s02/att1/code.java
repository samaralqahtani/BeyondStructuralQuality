public void execute() throws BuildException {
    Resources savedPath = path;
    String savedPathSep = pathSep;
    String savedDirSep = dirSep;

    try {
        handleReference();
        validateSetup();
        processResources();
    } finally {
        restoreState(savedPath, savedPathSep, savedDirSep);
    }
}

private void handleReference() throws BuildException {
    if (isReference()) {
        Object o = refid.getReferencedObject(getProject());
        if (!(o instanceof ResourceCollection)) {
            throw new BuildException("refid '" + refid.getRefId()
                + "' does not refer to a resource collection.");
        }
        getPath().add((ResourceCollection) o);
    }
}

private void processResources() throws BuildException {
    String fromDirSep = onWindows ? "\\" : "/";
    StringBuffer rslt = new StringBuffer();
    List<String> mappedFiles = getMappedFiles(fromDirSep);
    
    appendMappedFiles(rslt, mappedFiles, fromDirSep);
    setResultProperty(rslt);
}

private List<String> getMappedFiles(String fromDirSep) throws BuildException {
    ResourceCollection resources = isPreserveDuplicates() ? (ResourceCollection) path : new Union(path);
    List<String> result = new ArrayList<>();
    FileNameMapper mapperImpl = mapper == null ? new IdentityMapper() : mapper.getImplementation();
    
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

private void appendMappedFiles(StringBuffer rslt, List<String> mappedFiles, String fromDirSep) {
    boolean first = true;
    for (String elem : mappedFiles) {
        String mappedElem = mapElement(elem);
        
        if (!first) {
            rslt.append(pathSep);
        }
        first = false;

        StringTokenizer stDirectory = new StringTokenizer(mappedElem, fromDirSep, true);
        while (stDirectory.hasMoreTokens()) {
            String token = stDirectory.nextToken();
            rslt.append(fromDirSep.equals(token) ? dirSep : token);
        }
    }
}

private void setResultProperty(StringBuffer rslt) {
    if (setonempty || rslt.length() > 0) {
        String value = rslt.toString();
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