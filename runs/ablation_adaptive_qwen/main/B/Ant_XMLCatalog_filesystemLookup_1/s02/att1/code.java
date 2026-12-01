private InputSource filesystemLookup(ResourceLocation matchingEntry) {
    String uri = prepareUri(matchingEntry);
    URL baseURL = getBaseURL(matchingEntry);
    
    URL url = createURL(baseURL, uri);
    if (url == null) {
        url = handleURLException(uri);
    }
    
    return createInputSourceFromFileURL(url);
}

private String prepareUri(ResourceLocation matchingEntry) {
    String uri = matchingEntry.getLocation();
    // the following line seems to be necessary on Windows under JDK 1.2
    return uri.replace(File.separatorChar, '/');
}

private URL getBaseURL(ResourceLocation matchingEntry) {
    if (matchingEntry.getBase() != null) {
        return matchingEntry.getBase();
    }
    
    try {
        return FILE_UTILS.getFileURL(getProject().getBaseDir());
    } catch (MalformedURLException ex) {
        throw new BuildException("Project basedir cannot be converted to a URL");
    }
}

private URL createURL(URL baseURL, String uri) {
    try {
        return new URL(baseURL, uri);
    } catch (MalformedURLException ex) {
        return null;
    }
}

private URL handleURLException(String uri) {
    // this processing is useful under Windows when the location of the DTD
    // has been given as an absolute path
    // see Bugzilla Report 23913
    File testFile = new File(uri);
    if (testFile.exists() && testFile.canRead()) {
        log("uri : '" + uri + "' matches a readable file", Project.MSG_DEBUG);
        try {
            return FILE_UTILS.getFileURL(testFile);
        } catch (MalformedURLException ex1) {
            throw new BuildException("could not find an URL for :" + testFile.getAbsolutePath());
        }
    } else {
        log("uri : '" + uri + "' does not match a readable file", Project.MSG_DEBUG);
        return null;
    }
}

private InputSource createInputSourceFromFileURL(URL url) {
    if (url != null && url.getProtocol().equals("file")) {
        String fileName = FILE_UTILS.fromURI(url.toString());
        if (fileName != null) {
            log("fileName " + fileName, Project.MSG_DEBUG);
            File resFile = new File(fileName);
            if (resFile.exists() && resFile.canRead()) {
                try {
                    InputSource source = new InputSource(new FileInputStream(resFile));
                    String sysid = JAXPUtils.getSystemId(resFile);
                    source.setSystemId(sysid);
                    log("catalog entry matched a readable file: '"
                        + sysid + "'", Project.MSG_DEBUG);
                    return source;
                } catch (IOException ex) {
                    // ignore
                }
            }
        }
    }
    return null;
}