private InputSource filesystemLookup(ResourceLocation matchingEntry) {
    String uri = normalizeUri(matchingEntry.getLocation());
    URL baseURL = resolveBaseURL(matchingEntry);

    URL url = resolveURL(baseURL, uri);
    if (url == null) {
        url = handleMalformedURL(uri);
    }

    return createInputSourceFromURL(url);
}

private String normalizeUri(String uri) {
    return uri.replace(File.separatorChar, '/');
}

private URL resolveBaseURL(ResourceLocation matchingEntry) {
    if (matchingEntry.getBase() != null) {
        return matchingEntry.getBase();
    }
    try {
        return FILE_UTILS.getFileURL(getProject().getBaseDir());
    } catch (MalformedURLException ex) {
        throw new BuildException("Project basedir cannot be converted to a URL");
    }
}

private URL resolveURL(URL baseURL, String uri) {
    try {
        return new URL(baseURL, uri);
    } catch (MalformedURLException ex) {
        return null;
    }
}

private URL handleMalformedURL(String uri) {
    File testFile = new File(uri);
    if (testFile.exists() && testFile.canRead()) {
        log("uri : '" + uri + "' matches a readable file", Project.MSG_DEBUG);
        try {
            return FILE_UTILS.getFileURL(testFile);
        } catch (MalformedURLException ex) {
            throw new BuildException("Could not find a URL for: " + testFile.getAbsolutePath());
        }
    } else {
        log("uri : '" + uri + "' does not match a readable file", Project.MSG_DEBUG);
        return null;
    }
}

private InputSource createInputSourceFromURL(URL url) {
    if (url != null && "file".equals(url.getProtocol())) {
        String fileName = FILE_UTILS.fromURI(url.toString());
        if (fileName != null) {
            log("fileName " + fileName, Project.MSG_DEBUG);
            File resFile = new File(fileName);
            if (resFile.exists() && resFile.canRead()) {
                return createInputSourceFromFile(resFile);
            }
        }
    }
    return null;
}

private InputSource createInputSourceFromFile(File resFile) {
    try {
        InputSource source = new InputSource(new FileInputStream(resFile));
        String sysid = JAXPUtils.getSystemId(resFile);
        source.setSystemId(sysid);
        log("catalog entry matched a readable file: '" + sysid + "'", Project.MSG_DEBUG);
        return source;
    } catch (IOException ex) {
        log("Error creating InputSource from file: " + resFile.getAbsolutePath(), Project.MSG_DEBUG);
        return null;
    }
}