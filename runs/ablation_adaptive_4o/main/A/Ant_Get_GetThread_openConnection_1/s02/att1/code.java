private URLConnection openConnection(URL source) throws IOException {
    URLConnection connection = setupConnection(source);
    handleHttpSpecificSettings(connection);
    connectToRemoteSite(connection, source);
    return handleHttpResponse(connection, source);
}

private URLConnection setupConnection(URL source) throws IOException {
    URLConnection connection = source.openConnection();
    if (hasTimestamp) {
        connection.setIfModifiedSince(timestamp);
    }
    setAuthorizationHeader(connection);
    return connection;
}

private void setAuthorizationHeader(URLConnection connection) {
    if (uname != null || pword != null) {
        String credentials = uname + ":" + pword;
        String encoding = new Base64Converter().encode(credentials.getBytes());
        connection.setRequestProperty("Authorization", "Basic " + encoding);
    }
}

private void handleHttpSpecificSettings(URLConnection connection) {
    if (connection instanceof HttpURLConnection) {
        HttpURLConnection httpConnection = (HttpURLConnection) connection;
        httpConnection.setInstanceFollowRedirects(false);
        httpConnection.setUseCaches(httpUseCaches);
    }
}

private void connectToRemoteSite(URLConnection connection, URL source) throws IOException {
    try {
        connection.connect();
    } catch (NullPointerException e) {
        throw new BuildException("Failed to parse " + source.toString(), e);
    }
}

private URLConnection handleHttpResponse(URLConnection connection, URL source) throws IOException {
    if (!(connection instanceof HttpURLConnection)) {
        return connection;
    }

    HttpURLConnection httpConnection = (HttpURLConnection) connection;
    int responseCode = httpConnection.getResponseCode();

    if (isRedirect(responseCode)) {
        return handleRedirect(httpConnection, source);
    }

    if (isNotModified(responseCode, httpConnection)) {
        log("Not modified - so not downloaded", logLevel);
        return null;
    }

    if (isUnauthorized(responseCode)) {
        handleUnauthorized();
    }

    return connection;
}

private boolean isRedirect(int responseCode) {
    return responseCode == HttpURLConnection.HTTP_MOVED_PERM ||
           responseCode == HttpURLConnection.HTTP_MOVED_TEMP ||
           responseCode == HttpURLConnection.HTTP_SEE_OTHER;
}

private URLConnection handleRedirect(HttpURLConnection httpConnection, URL source) throws IOException {
    String newLocation = httpConnection.getHeaderField("Location");
    String message = source + (httpConnection.getResponseCode() == HttpURLConnection.HTTP_MOVED_PERM ? " permanently" : "") + " moved to " + newLocation;
    log(message, logLevel);

    URL newURL = new URL(source, newLocation);
    if (!redirectionAllowed(source, newURL)) {
        return null;
    }
    return openConnection(newURL);
}

private boolean isNotModified(int responseCode, HttpURLConnection httpConnection) {
    long lastModified = httpConnection.getLastModified();
    return responseCode == HttpURLConnection.HTTP_NOT_MODIFIED ||
           (lastModified != 0 && hasTimestamp && timestamp >= lastModified);
}

private boolean isUnauthorized(int responseCode) {
    return responseCode == HttpURLConnection.HTTP_UNAUTHORIZED;
}

private void handleUnauthorized() throws BuildException {
    String message = "HTTP Authorization failure";
    if (ignoreErrors) {
        log(message, logLevel);
    } else {
        throw new BuildException(message);
    }
}