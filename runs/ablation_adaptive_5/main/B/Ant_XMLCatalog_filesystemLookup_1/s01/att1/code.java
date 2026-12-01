private InputSource filesystemLookup(ResourceLocation matchingEntry) {
    String uri = matchingEntry.getLocation().replace(File.separatorChar, '/');
    URL url = resolveFileURL(uri, getBaseURL(matchingEntry));

    if (url == null || !"file".equals(url.getProtocol())) {
        return null;
    }

    return createInputSource(url);
}

private URL getBaseURL(ResourceLocation matchingEntry) {
    if (matchingEntry.getBase() != null) {
        return matchingEntry.getBase();
    }

    try {
        return FILE_UTILS.getFileURL(getProject().getBaseDir());
    } catch (MalformedURLException ex) {
        throw new BuildException(
            "Project basedir cannot be converted to a URL");
    }
}

private URL resolveFileURL(String uri, URL baseURL) {
    try {
        return new URL(baseURL, uri);
    } catch (MalformedURLException ex) {
        return resolveAbsoluteFileURL(uri);
    }
}

private URL resolveAbsoluteFileURL(String uri) {
    File file = new File(uri);
    if (!file.exists() || !file.canRead()) {
        log("uri : '" + uri + "' does not match a readable file",
            Project.MSG_DEBUG);
        return null;
    }

    log("uri : '" + uri + "' matches a readable file",
        Project.MSG_DEBUG);

    try {
        return FILE_UTILS.getFileURL(file);
    } catch (MalformedURLException ex) {
        throw new BuildException(
            "could not find an URL for :" + file.getAbsolutePath());
    }
}

private InputSource createInputSource(URL url) {
    String fileName = FILE_UTILS.fromURI(url.toString());
    if (fileName == null) {
        return null;
    }

    log("fileName " + fileName, Project.MSG_DEBUG);

    File file = new File(fileName);
    if (!file.exists() || !file.canRead()) {
        return null;
    }

    try {
        InputSource source = new InputSource(new FileInputStream(file));
        String systemId = JAXPUtils.getSystemId(file);
        source.setSystemId(systemId);
        log("catalog entry matched a readable file: '" + systemId + "'",
            Project.MSG_DEBUG);
        return source;
    } catch (IOException ex) {
        return null;
    }
}