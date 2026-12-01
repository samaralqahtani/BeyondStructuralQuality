private URLConnection openConnection(URL source) throws IOException {
    URLConnection connection = setupConnection(source);
    handleRedirects(connection, source);
    handleNotModified(connection);
    handleUnauthorized(connection);
    return connection;
}

private URLConnection setupConnection(URL source) throws IOException {
    URLConnection connection = source.openConnection();

    if (hasTimestamp) {
        connection.setIfModifiedSince(timestamp);
    }

    if (uname != null || pword != null) {
        String credentials = uname + ":" + pword;
        String encodedCredentials = new Base64Converter().encode(credentials.getBytes());
        connection.setRequestProperty("Authorization", "Basic " + encodedCredentials);
    }

    if (connection instanceof HttpURLConnection) {
        HttpURLConnection httpConnection = (HttpURLConnection) connection;
        httpConnection.setInstanceFollowRedirects(false);
        httpConnection.setUseCaches(httpUseCaches);
    }

    try {
        connection.connect();
    } catch (NullPointerException e) {
        throw new BuildException("Failed to parse " + source.toString(), e);
    }

    return connection;
}

private void handleRedirects(URLConnection connection, URL source) throws IOException {
    if (connection instanceof HttpURLConnection) {
        HttpURLConnection httpConnection = (HttpURLConnection) connection;
        int responseCode = httpConnection.getResponseCode();

        if (isRedirect(responseCode)) {
            String newLocation = httpConnection.getHeaderField("Location");
            logRedirect(source, responseCode, newLocation);

            URL newURL = new URL(source, newLocation);
            if (!redirectionAllowed(source, newURL)) {
                return;
            }

            openConnection(newURL);
        }
    }
}

private boolean isRedirect(int responseCode) {
    return responseCode == HttpURLConnection.HTTP_MOVED_PERM ||
           responseCode == HttpURLConnection.HTTP_MOVED_TEMP ||
           responseCode == HttpURLConnection.HTTP_SEE_OTHER;
}

private void logRedirect(URL source, int responseCode, String newLocation) {
    String message = source + (responseCode == HttpURLConnection.HTTP_MOVED_PERM ? " permanently" : "") + " moved to " + newLocation;
    log(message, logLevel);
}

private void handleNotModified(URLConnection connection) throws IOException {
    if (connection instanceof HttpURLConnection) {
        HttpURLConnection httpConnection = (HttpURLConnection) connection;
        int responseCode = httpConnection.getResponseCode();
        long lastModified = httpConnection.getLastModified();

        if (responseCode == HttpURLConnection.HTTP_NOT_MODIFIED ||
            (lastModified != 0 && hasTimestamp && timestamp >= lastModified)) {
            log("Not modified - so not downloaded", logLevel);
            throw new IOException("Not modified");
        }
    }
}

private void handleUnauthorized(URLConnection connection) throws IOException {
    if (connection instanceof HttpURLConnection) {
        HttpURLConnection httpConnection = (HttpURLConnection) connection;
        int responseCode = httpConnection.getResponseCode();

        if (responseCode == HttpURLConnection.HTTP_UNAUTHORIZED) {
            String message = "HTTP Authorization failure";
            if (ignoreErrors) {
                log(message, logLevel);
            } else {
                throw new BuildException(message);
            }
        }
    }
}