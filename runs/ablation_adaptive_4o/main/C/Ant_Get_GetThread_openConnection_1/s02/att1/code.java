private URLConnection openConnection(URL sourceUrl) throws IOException {
    URLConnection connection = setupConnection(sourceUrl);
    handleHttpSpecificSettings(connection);

    try {
        connection.connect();
    } catch (NullPointerException e) {
        throw new BuildException("Failed to parse " + source.toString(), e);
    }

    if (connection instanceof HttpURLConnection) {
        HttpURLConnection httpConnection = (HttpURLConnection) connection;
        int responseCode = httpConnection.getResponseCode();

        if (isRedirect(responseCode)) {
            return handleRedirect(sourceUrl, httpConnection);
        }

        if (isNotModified(httpConnection, responseCode)) {
            log("Not modified - so not downloaded", logLevel);
            return null;
        }

        if (isUnauthorized(responseCode)) {
            return handleUnauthorized();
        }
    }

    return connection;
}

private URLConnection setupConnection(URL sourceUrl) throws IOException {
    URLConnection connection = sourceUrl.openConnection();

    if (hasTimestamp) {
        connection.setIfModifiedSince(timestamp);
    }

    if (uname != null || pword != null) {
        String credentials = uname + ":" + pword;
        String encoding = new Base64Converter().encode(credentials.getBytes());
        connection.setRequestProperty("Authorization", "Basic " + encoding);
    }

    if (connection instanceof HttpURLConnection) {
        HttpURLConnection httpConnection = (HttpURLConnection) connection;
        httpConnection.setInstanceFollowRedirects(false);
        httpConnection.setUseCaches(httpUseCaches);
    }

    return connection;
}

private void handleHttpSpecificSettings(URLConnection connection) {
    if (connection instanceof HttpURLConnection) {
        HttpURLConnection httpConnection = (HttpURLConnection) connection;
        httpConnection.setInstanceFollowRedirects(false);
        httpConnection.setUseCaches(httpUseCaches);
    }
}

private boolean isRedirect(int responseCode) {
    return responseCode == HttpURLConnection.HTTP_MOVED_PERM ||
           responseCode == HttpURLConnection.HTTP_MOVED_TEMP ||
           responseCode == HttpURLConnection.HTTP_SEE_OTHER;
}

private URLConnection handleRedirect(URL sourceUrl, HttpURLConnection httpConnection) throws IOException {
    String newLocation = httpConnection.getHeaderField("Location");
    String message = sourceUrl + " moved to " + newLocation;
    log(message, logLevel);

    URL newURL = new URL(sourceUrl, newLocation);
    if (!redirectionAllowed(sourceUrl, newURL)) {
        return null;
    }

    return openConnection(newURL);
}

private boolean isNotModified(HttpURLConnection httpConnection, int responseCode) {
    long lastModified = httpConnection.getLastModified();
    return responseCode == HttpURLConnection.HTTP_NOT_MODIFIED ||
           (lastModified != 0 && hasTimestamp && timestamp >= lastModified);
}

private boolean isUnauthorized(int responseCode) {
    return responseCode == HttpURLConnection.HTTP_UNAUTHORIZED;
}

private URLConnection handleUnauthorized() throws BuildException {
    String message = "HTTP Authorization failure";
    if (ignoreErrors) {
        log(message, logLevel);
        return null;
    } else {
        throw new BuildException(message);
    }
}