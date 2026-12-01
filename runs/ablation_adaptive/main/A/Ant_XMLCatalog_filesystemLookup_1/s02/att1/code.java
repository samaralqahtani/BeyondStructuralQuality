private InputSource filesystemLookup(ResourceLocation matchingEntry) {
    String uri = getUri(matchingEntry);
    URL baseURL = getBaseURL(matchingEntry);
    URL url = getUrl(baseURL, uri);
    return getInputSource(url);
}

private String getUri(ResourceLocation matchingEntry) {
    String uri = matchingEntry.getLocation();
    return uri.replace(File.separatorChar, '/');
}

private URL getBaseURL(ResourceLocation matchingEntry) {
    URL baseURL = matchingEntry.getBase();
    if (baseURL == null) {
        try {
            baseURL = FILE_UTILS.getFileURL(getProject().getBaseDir());
        } catch (MalformedURLException ex) {
            throw new BuildException("Project basedir cannot be converted to a URL");
        }
    }
    return baseURL;
}

private URL getUrl(URL baseURL, String uri) {
    URL url = null;
    try {
        url = new URL(baseURL, uri);
    } catch (MalformedURLException ex) {
        url = handleMalformedURLException(uri);
    }
    return url;
}

private URL handleMalformedURLException(String uri) {
    URL url = null;
    File testFile = new File(uri);
    if (testFile.exists() && testFile.canRead()) {
        log("uri : '" + uri + "' matches a readable file", Project.MSG_DEBUG);
        try {
            url = FILE_UTILS.getFileURL(testFile);
        } catch (MalformedURLException ex1) {
            throw new BuildException("could not find an URL for :" + testFile.getAbsolutePath());
        }
    } else {
        log("uri : '" + uri + "' does not match a readable file", Project.MSG_DEBUG);
    }
    return url;
}

private InputSource getInputSource(URL url) {
    InputSource source = null;
    if (url != null && url.getProtocol().equals("file")) {
        String fileName = FILE_UTILS.fromURI(url.toString());
        if (fileName != null) {
            source = createInputSource(fileName);
        }
    }
    return source;
}

private InputSource createInputSource(String fileName) {
    InputSource source = null;
    File resFile = new File(fileName);
    if (resFile.exists() && resFile.canRead()) {
        try {
            source = new InputSource(new FileInputStream(resFile));
            String sysid = JAXPUtils.getSystemId(resFile);
            source.setSystemId(sysid);
            log("catalog entry matched a readable file: '" + sysid + "'", Project.MSG_DEBUG);
        } catch (IOException ex) {
            // ignore
        }
    }
    return source;
}