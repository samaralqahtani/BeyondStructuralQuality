private URLConnection openConnection(URL aSource) throws IOException {
    URLConnection connection = setupConnection(aSource);
    handleConnection(connection);
    return connection;
}

private URLConnection setupConnection(URL aSource) throws IOException {
    URLConnection connection = aSource.openConnection();
    if (hasTimestamp) {
        connection.setIfModifiedSince(timestamp);
    }
    setupCredentials(connection);
    setupHttpConnection(connection);
    return connection;
}

private void setupCredentials(URLConnection connection) {
    if (uname != null || pword != null) {
        String up = uname + ":" + pword;
        Base64Converter encoder = new Base64Converter();
        String encoding = encoder.encode(up.getBytes());
        connection.setRequestProperty("Authorization", "Basic " + encoding);
    }
}

private void setupHttpConnection(URLConnection connection) {
    if (connection instanceof HttpURLConnection) {
        ((HttpURLConnection) connection).setInstanceFollowRedirects(false);
        ((HttpURLConnection) connection).setUseCaches(httpUseCaches);
    }
}

private void handleConnection(URLConnection connection) throws IOException {
    try {
        connection.connect();
    } catch (NullPointerException e) {
        throw new BuildException("Failed to parse " + source.toString(), e);
    }
    if (connection instanceof HttpURLConnection) {
        handleHttpConnection((HttpURLConnection) connection);
    }
}

private void handleHttpConnection(HttpURLConnection httpConnection) throws IOException {
    int responseCode = httpConnection.getResponseCode();
    if (isRedirect(responseCode)) {
        handleRedirect(httpConnection, responseCode);
    } else if (isNotModified(responseCode, httpConnection.getLastModified())) {
        log("Not modified - so not downloaded", logLevel);
    } else if (responseCode == HttpURLConnection.HTTP_UNAUTHORIZED) {
        handleUnauthorized();
    }
}

private boolean isRedirect(int responseCode) {
    return responseCode == HttpURLConnection.HTTP_MOVED_PERM || 
           responseCode == HttpURLConnection.HTTP_MOVED_TEMP ||
           responseCode == HttpURLConnection.HTTP_SEE_OTHER;
}

private void handleRedirect(HttpURLConnection httpConnection, int responseCode) throws IOException {
    String newLocation = httpConnection.getHeaderField("Location");
    String message = aSource + (responseCode == HttpURLConnection.HTTP_MOVED_PERM ? " permanently" : "") + " moved to " + newLocation;
    log(message, logLevel);
    URL newURL = new URL(aSource, newLocation);
    if (redirectionAllowed(aSource, newURL)) {
        openConnection(newURL);
    }
}

private boolean isNotModified(int responseCode, long lastModified) {
    return responseCode == HttpURLConnection.HTTP_NOT_MODIFIED || 
           (lastModified != 0 && hasTimestamp && timestamp >= lastModified);
}

private void handleUnauthorized() {
    String message = "HTTP Authorization failure";
    if (ignoreErrors) {
        log(message, logLevel);
    } else {
        throw new BuildException(message);
    }
}