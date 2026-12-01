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
    connectToRemoteSite(connection);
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

private void connectToRemoteSite(URLConnection connection) throws BuildException {
    try {
        connection.connect();
    } catch (NullPointerException e) {
        throw new BuildException("Failed to parse " + source.toString(), e);
    }
}

private void handleConnection(URLConnection connection) throws IOException {
    if (connection instanceof HttpURLConnection) {
        HttpURLConnection httpConnection = (HttpURLConnection) connection;
        int responseCode = httpConnection.getResponseCode();
        handleHttpConnection(httpConnection, responseCode);
    }
}

private void handleHttpConnection(HttpURLConnection httpConnection, int responseCode) throws IOException {
    if (isMovedResponse(responseCode)) {
        handleMovedResponse(httpConnection, responseCode);
    } else if (isNotModifiedResponse(httpConnection, responseCode)) {
        log("Not modified - so not downloaded", logLevel);
    } else if (responseCode == HttpURLConnection.HTTP_UNAUTHORIZED) {
        handleUnauthorizedResponse();
    }
}

private boolean isMovedResponse(int responseCode) {
    return responseCode == HttpURLConnection.HTTP_MOVED_PERM || 
        responseCode == HttpURLConnection.HTTP_MOVED_TEMP ||
        responseCode == HttpURLConnection.HTTP_SEE_OTHER;
}

private void handleMovedResponse(HttpURLConnection httpConnection, int responseCode) throws IOException {
    String newLocation = httpConnection.getHeaderField("Location");
    String message = aSource + (responseCode == HttpURLConnection.HTTP_MOVED_PERM ? " permanently" : "") + " moved to " + newLocation;
    log(message, logLevel);
    URL newURL = new URL(aSource, newLocation);
    if (redirectionAllowed(aSource, newURL)) {
        openConnection(newURL);
    }
}

private boolean isNotModifiedResponse(HttpURLConnection httpConnection, int responseCode) {
    long lastModified = httpConnection.getLastModified();
    return responseCode == HttpURLConnection.HTTP_NOT_MODIFIED || 
        (lastModified != 0 && hasTimestamp && timestamp >= lastModified);
}

private void handleUnauthorizedResponse() throws BuildException {
    String message = "HTTP Authorization failure";
    if (ignoreErrors) {
        log(message, logLevel);
    } else {
        throw new BuildException(message);
    }
}