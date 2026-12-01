private InputSource filesystemLookup(ResourceLocation matchingEntry) {
    String uri = matchingEntry.getLocation().replace(File.separatorChar, '/');
    URL baseURL = getBaseURL(matchingEntry);

    URL url = getURL(baseURL, uri);
    if (url != null && url.getProtocol().equals("file")) {
        return createInputSource(url);
    }
    return null;
}

private URL getBaseURL(ResourceLocation matchingEntry) {
    if (matchingEntry.getBase() != null) {
        return matchingEntry.getBase();
    } else {
        try {
            return FILE_UTILS.getFileURL(getProject().getBaseDir());
        } catch (MalformedURLException ex) {
            throw new BuildException("Project basedir cannot be converted to a URL");
        }
    }
}

private URL getURL(URL baseURL, String uri) {
    try {
        return new URL(baseURL, uri);
    } catch (MalformedURLException ex) {
        return getFileURL(uri);
    }
}

private URL getFileURL(String uri) {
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

private InputSource createInputSource(URL url) {
    String fileName = FILE_UTILS.fromURI(url.toString());
    if (fileName != null) {
        File resFile = new File(fileName);
        if (resFile.exists() && resFile.canRead()) {
            try {
                InputSource source = new InputSource(new FileInputStream(resFile));
                String sysid = JAXPUtils.getSystemId(resFile);
                source.setSystemId(sysid);
                log("catalog entry matched a readable file: '" + sysid + "'", Project.MSG_DEBUG);
                return source;
            } catch (IOException ex) {
                // ignore
            }
        }
    }
    return null;
}