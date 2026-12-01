private URLConnection openConnection(URL sourceUrl) throws IOException {
    URLConnection connection = createConnection(sourceUrl);
    connect(connection, sourceUrl);

    if (!(connection instanceof HttpURLConnection)) {
        return connection;
    }

    return handleHttpResponse(sourceUrl, (HttpURLConnection) connection);
}

private URLConnection createConnection(URL sourceUrl) throws IOException {
    URLConnection connection = sourceUrl.openConnection();

    if (hasTimestamp) {
        connection.setIfModifiedSince(timestamp);
    }

    setAuthorizationHeader(connection);
    configureHttpConnection(connection);

    return connection;
}

private void setAuthorizationHeader(URLConnection connection) {
    if (uname == null && pword == null) {
        return;
    }

    String credentials = uname + ":" + pword;
    String encoding = new Base64Converter().encode(credentials.getBytes());
    connection.setRequestProperty("Authorization", "Basic " + encoding);
}

private void configureHttpConnection(URLConnection connection) {
    if (!(connection instanceof HttpURLConnection)) {
        return;
    }

    HttpURLConnection httpConnection = (HttpURLConnection) connection;
    httpConnection.setInstanceFollowRedirects(false);
    httpConnection.setUseCaches(httpUseCaches);
}

private void connect(URLConnection connection, URL sourceUrl) throws IOException {
    try {
        connection.connect();
    } catch (NullPointerException e) {
        throw new BuildException("Failed to parse " + sourceUrl, e);
    }
}

private URLConnection handleHttpResponse(
        URL sourceUrl, HttpURLConnection connection) throws IOException {
    int responseCode = connection.getResponseCode();

    if (isRedirect(responseCode)) {
        return followRedirect(sourceUrl, connection, responseCode);
    }

    if (isNotModified(connection, responseCode)) {
        log("Not modified - so not downloaded", logLevel);
        return null;
    }

    if (responseCode == HttpURLConnection.HTTP_UNAUTHORIZED) {
        return handleAuthorizationFailure();
    }

    return connection;
}

private boolean isRedirect(int responseCode) {
    return responseCode == HttpURLConnection.HTTP_MOVED_PERM
            || responseCode == HttpURLConnection.HTTP_MOVED_TEMP
            || responseCode == HttpURLConnection.HTTP_SEE_OTHER;
}

private URLConnection followRedirect(
        URL sourceUrl,
        HttpURLConnection connection,
        int responseCode) throws IOException {
    String newLocation = connection.getHeaderField("Location");
    String permanence = responseCode == HttpURLConnection.HTTP_MOVED_PERM
            ? " permanently"
            : "";

    log(sourceUrl + permanence + " moved to " + newLocation, logLevel);

    URL redirectedUrl = new URL(sourceUrl, newLocation);
    if (!redirectionAllowed(sourceUrl, redirectedUrl)) {
        return null;
    }

    return openConnection(redirectedUrl);
}

private boolean isNotModified(
        HttpURLConnection connection, int responseCode) {
    if (responseCode == HttpURLConnection.HTTP_NOT_MODIFIED) {
        return true;
    }

    long lastModified = connection.getLastModified();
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