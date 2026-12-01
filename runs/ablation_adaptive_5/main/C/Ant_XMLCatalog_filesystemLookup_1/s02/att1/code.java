private InputSource filesystemLookup(ResourceLocation matchingEntry) {
    String uri = matchingEntry.getLocation().replace(File.separatorChar, '/');
    URL url = resolveFileURL(uri, getBaseURL(matchingEntry));

    if (url == null || !"file".equals(url.getProtocol())) {
        return null;
    }

    String fileName = FILE_UTILS.fromURI(url.toString());
    if (fileName == null) {
        return null;
    }

    log("fileName " + fileName, Project.MSG_DEBUG);
    return createInputSource(new File(fileName));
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
    if (!isReadable(file)) {
        log("uri : '" + uri
            + "' does not match a readable file", Project.MSG_DEBUG);
        return null;
    }

    log("uri : '" + uri + "' matches a readable file", Project.MSG_DEBUG);

    try {
        return FILE_UTILS.getFileURL(file);
    } catch (MalformedURLException ex) {
        throw new BuildException(
            "could not find an URL for :" + file.getAbsolutePath());
    }
}

private InputSource createInputSource(File file) {
    if (!isReadable(file)) {
        return null;
    }

    try {
        InputSource source = new InputSource(new FileInputStream(file));
        String systemId = JAXPUtils.getSystemId(file);
        source.setSystemId(systemId);
        log("catalog entry matched a readable file: '"
            + systemId + "'", Project.MSG_DEBUG);
        return source;
    } catch (IOException ex) {
        return null;
    }
}

private boolean isReadable(File file) {
    return file.exists() && file.canRead();
}