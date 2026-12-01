private URLConnection openConnection(URL source) throws IOException {
    URLConnection connection = setupConnection(source);
    handleHttpSpecifics(connection, source);
    return connection;
}

private URLConnection setupConnection(URL source) throws IOException {
    URLConnection connection = source.openConnection();
    configureHeaders(connection);
    configureHttpConnection(connection);
    connectToRemoteSite(connection, source);
    return connection;
}

private void configureHeaders(URLConnection connection) {
    if (hasTimestamp) {
        connection.setIfModifiedSince(timestamp);
    }
    if (uname != null || pword != null) {
        String credentials = uname + ":" + pword;
        String encoding = new Base64Converter().encode(credentials.getBytes());
        connection.setRequestProperty("Authorization", "Basic " + encoding);
    }
}

private void configureHttpConnection(URLConnection connection) {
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

private void handleHttpSpecifics(URLConnection connection, URL source) throws IOException {
    if (!(connection instanceof HttpURLConnection)) {
        return;
    }

    HttpURLConnection httpConnection = (HttpURLConnection) connection;
    int responseCode = httpConnection.getResponseCode();

    if (isRedirect(responseCode)) {
        handleRedirect(httpConnection, source);
    } else if (isNotModified(httpConnection, responseCode)) {
        log("Not modified - so not downloaded", logLevel);
        throw new IOException("Not modified");
    } else if (responseCode == HttpURLConnection.HTTP_UNAUTHORIZED) {
        handleUnauthorized();
    }
}

private boolean isRedirect(int responseCode) {
    return responseCode == HttpURLConnection.HTTP_MOVED_PERM ||
           responseCode == HttpURLConnection.HTTP_MOVED_TEMP ||
           responseCode == HttpURLConnection.HTTP_SEE_OTHER;
}

private void handleRedirect(HttpURLConnection httpConnection, URL source) throws IOException {
    String newLocation = httpConnection.getHeaderField("Location");
    log(source + " moved to " + newLocation, logLevel);
    URL newURL = new URL(source, newLocation);

    if (!redirectionAllowed(source, newURL)) {
        throw new IOException("Redirection not allowed");
    }

    openConnection(newURL);
}

private boolean isNotModified(HttpURLConnection httpConnection, int responseCode) {
    long lastModified = httpConnection.getLastModified();
    return responseCode == HttpURLConnection.HTTP_NOT_MODIFIED ||
           (lastModified != 0 && hasTimestamp && timestamp >= lastModified);
}

private void handleUnauthorized() throws IOException {
    String message = "HTTP Authorization failure";
    if (ignoreErrors) {
        log(message, logLevel);
    } else {
        throw new BuildException(message);
    }
}