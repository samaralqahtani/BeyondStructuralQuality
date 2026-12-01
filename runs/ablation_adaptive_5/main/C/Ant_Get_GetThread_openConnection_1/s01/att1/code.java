private URLConnection openConnection(URL aSource) throws IOException {
    URLConnection urlConnection = aSource.openConnection();
    configureConnection(urlConnection);
    connect(urlConnection);

    if (urlConnection instanceof HttpURLConnection) {
        return processHttpConnection(aSource,
                (HttpURLConnection) urlConnection);
    }
    return urlConnection;
}

private void configureConnection(URLConnection urlConnection) {
    if (hasTimestamp) {
        urlConnection.setIfModifiedSince(timestamp);
    }

    if (uname != null || pword != null) {
        String credentials = uname + ":" + pword;
        Base64Converter encoder = new Base64Converter();
        String encoding = encoder.encode(credentials.getBytes());
        urlConnection.setRequestProperty(
                "Authorization", "Basic " + encoding);
    }

    if (urlConnection instanceof HttpURLConnection) {
        HttpURLConnection httpConnection =
                (HttpURLConnection) urlConnection;
        httpConnection.setInstanceFollowRedirects(false);
        httpConnection.setUseCaches(httpUseCaches);
    }
}

private void connect(URLConnection urlConnection) throws IOException {
    try {
        urlConnection.connect();
    } catch (NullPointerException e) {
        throw new BuildException(
                "Failed to parse " + source.toString(), e);
    }
}

private URLConnection processHttpConnection(
        URL aSource, HttpURLConnection httpConnection) throws IOException {
    int responseCode = httpConnection.getResponseCode();

    if (isRedirect(responseCode)) {
        return followRedirect(aSource, httpConnection, responseCode);
    }

    if (isNotModified(httpConnection, responseCode)) {
        log("Not modified - so not downloaded", logLevel);
        return null;
    }

    if (responseCode == HttpURLConnection.HTTP_UNAUTHORIZED) {
        return handleAuthorizationFailure();
    }

    return httpConnection;
}

private boolean isRedirect(int responseCode) {
    return responseCode == HttpURLConnection.HTTP_MOVED_PERM
            || responseCode == HttpURLConnection.HTTP_MOVED_TEMP
            || responseCode == HttpURLConnection.HTTP_SEE_OTHER;
}

private URLConnection followRedirect(
        URL aSource,
        HttpURLConnection httpConnection,
        int responseCode) throws IOException {
    String newLocation = httpConnection.getHeaderField("Location");
    String message = aSource
            + (responseCode == HttpURLConnection.HTTP_MOVED_PERM
                    ? " permanently" : "")
            + " moved to " + newLocation;
    log(message, logLevel);

    URL newURL = new URL(aSource, newLocation);
    if (!redirectionAllowed(aSource, newURL)) {
        return null;
    }
    return openConnection(newURL);
}

private boolean isNotModified(
        HttpURLConnection httpConnection, int responseCode) {
    if (responseCode == HttpURLConnection.HTTP_NOT_MODIFIED) {
        return true;
    }

    long lastModified = httpConnection.getLastModified();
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