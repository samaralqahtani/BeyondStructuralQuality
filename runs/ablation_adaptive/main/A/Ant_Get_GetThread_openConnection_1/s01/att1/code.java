private URLConnection openConnection(URL aSource) throws IOException {
    URLConnection connection = setupConnection(aSource);
    handleConnectionType(connection);
    connectToRemoteSite(connection);
    handleHttpConnection(connection, aSource);
    return connection;
}

private URLConnection setupConnection(URL aSource) throws IOException {
    URLConnection connection = aSource.openConnection();
    if (hasTimestamp) {
        connection.setIfModifiedSince(timestamp);
    }
    setCredentials(connection);
    return connection;
}

private void setCredentials(URLConnection connection) {
    if (uname != null || pword != null) {
        String up = uname + ":" + pword;
        Base64Converter encoder = new Base64Converter();
        String encoding = encoder.encode(up.getBytes());
        connection.setRequestProperty("Authorization", "Basic " + encoding);
    }
}

private void handleConnectionType(URLConnection connection) {
    if (connection instanceof HttpURLConnection) {
        HttpURLConnection httpConnection = (HttpURLConnection) connection;
        httpConnection.setInstanceFollowRedirects(false);
        httpConnection.setUseCaches(httpUseCaches);
    }
}

private void connectToRemoteSite(URLConnection connection) {
    try {
        connection.connect();
    } catch (NullPointerException e) {
        throw new BuildException("Failed to parse " + source.toString(), e);
    }
}

private void handleHttpConnection(URLConnection connection, URL aSource) throws IOException {
    if (connection instanceof HttpURLConnection) {
        HttpURLConnection httpConnection = (HttpURLConnection) connection;
        handleMovedResponse(httpConnection, aSource);
        handleNotModifiedResponse(httpConnection);
        handleUnauthorizedResponse(httpConnection);
    }
}

private void handleMovedResponse(HttpURLConnection httpConnection, URL aSource) throws IOException {
    int responseCode = httpConnection.getResponseCode();
    if (responseCode == HttpURLConnection.HTTP_MOVED_PERM || responseCode == HttpURLConnection.HTTP_MOVED_TEMP || responseCode == HttpURLConnection.HTTP_SEE_OTHER) {
        String newLocation = httpConnection.getHeaderField("Location");
        String message = aSource + (responseCode == HttpURLConnection.HTTP_MOVED_PERM ? " permanently" : "") + " moved to " + newLocation;
        log(message, logLevel);
        URL newURL = new URL(aSource, newLocation);
        if (!redirectionAllowed(aSource, newURL)) {
            return null;
        }
        openConnection(newURL);
    }
}

private void handleNotModifiedResponse(HttpURLConnection httpConnection) {
    int responseCode = httpConnection.getResponseCode();
    long lastModified = httpConnection.getLastModified();
    if (responseCode == HttpURLConnection.HTTP_NOT_MODIFIED || (lastModified != 0 && hasTimestamp && timestamp >= lastModified)) {
        log("Not modified - so not downloaded", logLevel);
        return null;
    }
}

private void handleUnauthorizedResponse(HttpURLConnection httpConnection) {
    int responseCode = httpConnection.getResponseCode();
    if (responseCode == HttpURLConnection.HTTP_UNAUTHORIZED) {
        String message = "HTTP Authorization failure";
        if (ignoreErrors) {
            log(message, logLevel);
            return null;
        } else {
            throw new BuildException(message);
        }
    }
}