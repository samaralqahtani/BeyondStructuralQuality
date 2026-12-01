private InputSource filesystemLookup(ResourceLocation matchingEntry) {
    String uri = normalizePath(matchingEntry.getLocation());
    URL url = resolveUrl(resolveBaseUrl(matchingEntry), uri);

    if (url == null || !"file".equals(url.getProtocol())) {
        return null;
    }

    return createInputSource(url);
}

private String normalizePath(String path) {
    return path.replace(File.separatorChar, '/');
}

private URL resolveBaseUrl(ResourceLocation resourceLocation) {
    if (resourceLocation.getBase() != null) {
        return resourceLocation.getBase();
    }

    try {
        return FILE_UTILS.getFileURL(getProject().getBaseDir());
    } catch (MalformedURLException ex) {
        throw new BuildException("Project basedir cannot be converted to a URL");
    }
}

private URL resolveUrl(URL baseUrl, String uri) {
    try {
        return new URL(baseUrl, uri);
    } catch (MalformedURLException ex) {
        return resolveReadableFileUrl(uri);
    }
}

private URL resolveReadableFileUrl(String uri) {
    File file = new File(uri);
    if (!isReadable(file)) {
        log("uri : '" + uri + "' does not match a readable file",
            Project.MSG_DEBUG);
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

private InputSource createInputSource(URL url) {
    String fileName = FILE_UTILS.fromURI(url.toString());
    if (fileName == null) {
        return null;
    }

    log("fileName " + fileName, Project.MSG_DEBUG);

    File file = new File(fileName);
    if (!isReadable(file)) {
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

private boolean isReadable(File file) {
    return file.exists() && file.canRead();
}