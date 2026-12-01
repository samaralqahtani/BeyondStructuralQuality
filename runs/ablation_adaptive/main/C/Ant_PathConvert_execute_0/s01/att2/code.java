public void execute() throws BuildException {
    Resources savedPath = path;
    String savedPathSep = pathSep;
    String savedDirSep = dirSep;

    try {
        validateReference();
        validateSetup();

        String fromDirSep = onWindows ? "\\" : "/";
        StringBuffer rslt = new StringBuffer();

        ResourceCollection resources = getResourceCollection();
        List mappedResources = getMappedResources(resources);

        boolean first = true;
        for (Iterator mappedIter = mappedResources.iterator(); mappedIter.hasNext(); ) {
            String elem = mapElement((String) mappedIter.next());

            if (!first) {
                rslt.append(pathSep);
            }
            first = false;

            rslt.append(convertPathSeparators(elem, fromDirSep));
        }

        setPropertyOrLog(rslt);
    } finally {
        path = savedPath;
        dirSep = savedDirSep;
        pathSep = savedPathSep;
    }
}

private void validateReference() throws BuildException {
    if (isReference()) {
        Object o = refid.getReferencedObject(getProject());
        if (!(o instanceof ResourceCollection)) {
            throw new BuildException("refid '" + refid.getRefId() + "' does not refer to a resource collection.");
        }
        getPath().add((ResourceCollection) o);
    }
}

private ResourceCollection getResourceCollection() {
    return isPreserveDuplicates() ? (ResourceCollection) path : new Union(path);
}

private List getMappedResources(ResourceCollection resources) {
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

private String convertPathSeparators(String elem, String fromDirSep) {
    StringBuffer result = new StringBuffer();
    StringTokenizer stDirectory = new StringTokenizer(elem, fromDirSep, true);
    while (stDirectory.hasMoreTokens()) {
        String token = stDirectory.nextToken();
        result.append(fromDirSep.equals(token) ? dirSep : token);
    }
    return result.toString();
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