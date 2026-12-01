private URLConnection openConnection(URL sourceUrl) throws IOException {
    URLConnection connection = setupConnection(sourceUrl);
    handleConnectionHeaders(connection);
    connectToRemoteSite(connection, sourceUrl);
    return handleHttpResponse(connection, sourceUrl);
}

private URLConnection setupConnection(URL sourceUrl) throws IOException {
    URLConnection connection = sourceUrl.openConnection();
    if (connection instanceof HttpURLConnection) {
        HttpURLConnection httpConnection = (HttpURLConnection) connection;
        httpConnection.setInstanceFollowRedirects(false);
        httpConnection.setUseCaches(httpUseCaches);
    }
    return connection;
}

private void handleConnectionHeaders(URLConnection connection) {
    if (hasTimestamp) {
        connection.setIfModifiedSince(timestamp);
    }
    if (uname != null || pword != null) {
        String credentials = uname + ":" + pword;
        String encodedCredentials = new Base64Converter().encode(credentials.getBytes());
        connection.setRequestProperty("Authorization", "Basic " + encodedCredentials);
    }
}

private void connectToRemoteSite(URLConnection connection, URL sourceUrl) throws IOException {
    try {
        connection.connect();
    } catch (NullPointerException e) {
        throw new BuildException("Failed to parse " + sourceUrl.toString(), e);
    }
}

private URLConnection handleHttpResponse(URLConnection connection, URL sourceUrl) throws IOException {
    if (!(connection instanceof HttpURLConnection)) {
        return connection;
    }

    HttpURLConnection httpConnection = (HttpURLConnection) connection;
    int responseCode = httpConnection.getResponseCode();

    if (isRedirect(responseCode)) {
        return handleRedirect(httpConnection, sourceUrl);
    }

    if (isNotModified(responseCode, httpConnection)) {
        log("Not modified - so not downloaded", logLevel);
        return null;
    }

    if (isUnauthorized(responseCode)) {
        handleUnauthorized();
        return null;
    }

    return connection;
}

private boolean isRedirect(int responseCode) {
    return responseCode == HttpURLConnection.HTTP_MOVED_PERM ||
           responseCode == HttpURLConnection.HTTP_MOVED_TEMP ||
           responseCode == HttpURLConnection.HTTP_SEE_OTHER;
}

private URLConnection handleRedirect(HttpURLConnection httpConnection, URL sourceUrl) throws IOException {
    String newLocation = httpConnection.getHeaderField("Location");
    log(sourceUrl + " moved to " + newLocation, logLevel);
    URL newURL = new URL(sourceUrl, newLocation);

    if (!redirectionAllowed(sourceUrl, newURL)) {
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