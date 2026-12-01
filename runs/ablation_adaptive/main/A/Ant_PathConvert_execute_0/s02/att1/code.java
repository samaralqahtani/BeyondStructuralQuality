public void execute() throws BuildException {
    Resources savedPath = path;
    String savedPathSep = pathSep;
    String savedDirSep = dirSep;

    try {
        handleReference();
        validateSetup();
        String fromDirSep = onWindows ? "\\" : "/";
        StringBuffer rslt = new StringBuffer();
        List<String> mappedFiles = getMappedFiles(fromDirSep);
        String result = convertPathAndFileSeparator(mappedFiles, fromDirSep, rslt);
        setProperty(result);
    } finally {
        resetPath(savedPath, savedDirSep, savedPathSep);
    }
}

private void handleReference() {
    if (isReference()) {
        Object o = refid.getReferencedObject(getProject());
        if (!(o instanceof ResourceCollection)) {
            throw new BuildException("refid '" + refid.getRefId()
                    + "' does not refer to a resource collection.");
        }
        getPath().add((ResourceCollection) o);
    }
}

private List<String> getMappedFiles(String fromDirSep) {
    ResourceCollection resources = isPreserveDuplicates() ? (ResourceCollection) path : new Union(path);
    List<String> ret = new ArrayList<>();
    FileNameMapper mapperImpl = mapper == null ? new IdentityMapper() : mapper.getImplementation();
    for (Iterator iter = resources.iterator(); iter.hasNext(); ) {
        String[] mapped = mapperImpl.mapFileName(String.valueOf(iter.next()));
        for (int m = 0; mapped != null && m < mapped.length; ++m) {
            ret.add(mapped[m]);
        }
    }
    return ret;
}

private String convertPathAndFileSeparator(List<String> mappedFiles, String fromDirSep, StringBuffer rslt) {
    boolean first = true;
    for (String mappedFile : mappedFiles) {
        String elem = mapElement(mappedFile);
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

private void setProperty(String value) {
    if (setonempty || value.length() > 0) {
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