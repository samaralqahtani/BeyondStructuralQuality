private URLConnection openConnection(URL aSource) throws IOException {
    URLConnection connection = setupConnection(aSource);
    connection = handleConnection(connection, aSource);
    return connection;
}

private URLConnection setupConnection(URL aSource) throws IOException {
    URLConnection connection = aSource.openConnection();
    if (hasTimestamp) {
        connection.setIfModifiedSince(timestamp);
    }
    setCredentials(connection);
    setHttpURLConnectionProperties(connection);
    connectToRemoteSite(connection);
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

private void setHttpURLConnectionProperties(URLConnection connection) {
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

private URLConnection handleConnection(URLConnection connection, URL aSource) throws IOException {
    if (connection instanceof HttpURLConnection) {
        HttpURLConnection httpConnection = (HttpURLConnection) connection;
        int responseCode = httpConnection.getResponseCode();
        connection = handleHttpResponses(httpConnection, responseCode, aSource);
    }
    return connection;
}

private URLConnection handleHttpResponses(HttpURLConnection httpConnection, int responseCode, URL aSource) throws IOException {
    if (isRedirectionResponse(responseCode)) {
        return handleRedirection(httpConnection, responseCode, aSource);
    } else if (isNotModifiedResponse(httpConnection, responseCode)) {
        log("Not modified - so not downloaded", logLevel);
        return null;
    } else if (responseCode == HttpURLConnection.HTTP_UNAUTHORIZED) {
        handleUnauthorizedResponse();
    }
    return httpConnection;
}

private boolean isRedirectionResponse(int responseCode) {
    return responseCode == HttpURLConnection.HTTP_MOVED_PERM || 
            responseCode == HttpURLConnection.HTTP_MOVED_TEMP ||
            responseCode == HttpURLConnection.HTTP_SEE_OTHER;
}

private URLConnection handleRedirection(HttpURLConnection httpConnection, int responseCode, URL aSource) throws IOException {
    String newLocation = httpConnection.getHeaderField("Location");
    String message = aSource + (responseCode == HttpURLConnection.HTTP_MOVED_PERM ? " permanently" : "") + " moved to " + newLocation;
    log(message, logLevel);
    URL newURL = new URL(aSource, newLocation);
    if (redirectionAllowed(aSource, newURL)) {
        return openConnection(newURL);
    }
    return null;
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