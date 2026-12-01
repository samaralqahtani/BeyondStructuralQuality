public void execute() throws BuildException {
    Resources savedPath = path;
    String savedPathSep = pathSep; 
    String savedDirSep = dirSep; 

    try {
        validateReference();
        validateSetup(); 

        String fromDirSep = onWindows ? "\\" : "/";

        StringBuffer rslt = new StringBuffer();

        ResourceCollection resources = isPreserveDuplicates() ? (ResourceCollection) path : new Union(path);
        List ret = mapResources(resources);

        boolean first = true;
        for (Iterator mappedIter = ret.iterator(); mappedIter.hasNext(); ) {
            String elem = mapElement((String) mappedIter.next()); 
            first = appendElement(rslt, elem, fromDirSep, first);
        }

        setPropertyOrLog(rslt);
    } finally {
        resetPath(savedPath, savedDirSep, savedPathSep);
    }
}

private void validateReference() throws BuildException {
    if (isReference()) {
        Object o = refid.getReferencedObject(getProject());
        if (!(o instanceof ResourceCollection)) {
            throw new BuildException("refid '" + refid.getRefId()
                + "' does not refer to a resource collection.");
        }
        getPath().add((ResourceCollection) o);
    }
}

private List mapResources(ResourceCollection resources) {
    List ret = new ArrayList();
    FileNameMapper mapperImpl = mapper == null ? new IdentityMapper() : mapper.getImplementation();
    for (Iterator iter = resources.iterator(); iter.hasNext(); ) {
        String[] mapped = mapperImpl.mapFileName(String.valueOf(iter.next()));
        for (int m = 0; mapped != null && m < mapped.length; ++m) {
            ret.add(mapped[m]);
        }
    }
    return ret;
}

private boolean appendElement(StringBuffer rslt, String elem, String fromDirSep, boolean first) {
    if (!first) {
        rslt.append(pathSep);
    }

    StringTokenizer stDirectory = new StringTokenizer(elem, fromDirSep, true);

    while (stDirectory.hasMoreTokens()) {
        String token = stDirectory.nextToken();
        rslt.append(fromDirSep.equals(token) ? dirSep : token);
    }

    return false;
}

private void setPropertyOrLog(StringBuffer rslt) {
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

private void resetPath(Resources savedPath, String savedDirSep, String savedPathSep) {
    path = savedPath;
    dirSep = savedDirSep;
    pathSep = savedPathSep;
}