private URLConnection openConnection(URL aSource) throws IOException {
    URLConnection newConnection = aSource.openConnection();

    configureConnection(newConnection);
    connect(newConnection);

    if (newConnection instanceof HttpURLConnection) {
        return processHttpConnection(
                aSource, (HttpURLConnection) newConnection);
    }
    return newConnection;
}

private void configureConnection(URLConnection newConnection) {
    if (hasTimestamp) {
        newConnection.setIfModifiedSince(timestamp);
    }

    setAuthorizationHeader(newConnection);

    if (newConnection instanceof HttpURLConnection) {
        HttpURLConnection httpConnection =
                (HttpURLConnection) newConnection;
        httpConnection.setInstanceFollowRedirects(false);
        httpConnection.setUseCaches(httpUseCaches);
    }
}

private void setAuthorizationHeader(URLConnection newConnection) {
    if (uname == null && pword == null) {
        return;
    }

    String credentials = uname + ":" + pword;
    Base64Converter encoder = new Base64Converter();
    String encoding = encoder.encode(credentials.getBytes());
    newConnection.setRequestProperty(
            "Authorization", "Basic " + encoding);
}

private void connect(URLConnection newConnection) throws IOException {
    try {
        newConnection.connect();
    } catch (NullPointerException e) {
        throw new BuildException(
                "Failed to parse " + source.toString(), e);
    }
}

private URLConnection processHttpConnection(
        URL currentSource, HttpURLConnection httpConnection)
        throws IOException {
    int responseCode = httpConnection.getResponseCode();

    if (isRedirect(responseCode)) {
        return followRedirect(
                currentSource, httpConnection, responseCode);
    }

    if (isNotModified(httpConnection, responseCode)) {
        log("Not modified - so not downloaded", logLevel);
        return null;
    }

    if (responseCode == HttpURLConnection.HTTP_UNAUTHORIZED) {
        return handleAuthorizationFailure();
    }

    return httpConnection;
}

private boolean isRedirect(int responseCode) {
    return responseCode == HttpURLConnection.HTTP_MOVED_PERM
            || responseCode == HttpURLConnection.HTTP_MOVED_TEMP
            || responseCode == HttpURLConnection.HTTP_SEE_OTHER;
}

private URLConnection followRedirect(
        URL currentSource, HttpURLConnection httpConnection,
        int responseCode) throws IOException {
    String newLocation = httpConnection.getHeaderField("Location");
    String permanence =
            responseCode == HttpURLConnection.HTTP_MOVED_PERM
            ? " permanently" : "";

    log(currentSource + permanence + " moved to " + newLocation,
            logLevel);

    URL newURL = new URL(currentSource, newLocation);
    if (!redirectionAllowed(currentSource, newURL)) {
        return null;
    }
    return openConnection(newURL);
}

private boolean isNotModified(
        HttpURLConnection httpConnection, int responseCode) {
    if (responseCode == HttpURLConnection.HTTP_NOT_MODIFIED) {
        return true;
    }

    long lastModified = httpConnection.getLastModified();
    return lastModified != 0
            && hasTimestamp
            && timestamp >= lastModified;
}

private URLConnection handleAuthorizationFailure() {
    String message = "HTTP Authorization failure";
    if (ignoreErrors) {
        log(message, logLevel);
        return null;
    }
    throw new BuildException(message);
}