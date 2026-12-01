private URLConnection openConnection(URL aSource) throws IOException {
    // set up the URL connection
    URLConnection connection = aSource.openConnection();
    
    // configure connection headers
    configureConnectionHeaders(connection, aSource);
    
    // connect to the remote site (may take some time)
    try {
        connection.connect();
    } catch (NullPointerException e) {
        // bad URLs can trigger NPEs in some JVMs
        throw new BuildException("Failed to parse " + source.toString(), e);
    }

    // Handle HTTP-specific responses
    if (connection instanceof HttpURLConnection) {
        HttpURLConnection httpConnection = (HttpURLConnection) connection;
        int responseCode = httpConnection.getResponseCode();
        
        // Handle redirects
        if (isRedirectResponse(responseCode)) {
            if (!handleRedirect(aSource, httpConnection, responseCode)) {
                return null;
            }
        }
        // Handle not modified response
        else if (isNotModifiedResponse(httpConnection, responseCode)) {
            log("Not modified - so not downloaded", logLevel);
            return null;
        }
        // Handle authorization failure
        else if (responseCode == HttpURLConnection.HTTP_UNAUTHORIZED) {
            return handleUnauthorizedResponse();
        }
    }

    return connection;
}

private void configureConnectionHeaders(URLConnection connection, URL aSource) throws IOException {
    // modify the headers
    // NB: things like user authentication could go in here too.
    if (hasTimestamp) {
        connection.setIfModifiedSince(timestamp);
    }
    
    // prepare Java 1.1 style credentials
    if (uname != null || pword != null) {
        String up = uname + ":" + pword;
        String encoding;
        // we do not use the sun impl for portability,
        // and always use our own implementation for consistent
        // testing
        Base64Converter encoder = new Base64Converter();
        encoding = encoder.encode(up.getBytes());
        connection.setRequestProperty("Authorization", "Basic " + encoding);
    }

    if (connection instanceof HttpURLConnection) {
        ((HttpURLConnection) connection).setInstanceFollowRedirects(false);
        ((HttpURLConnection) connection).setUseCaches(httpUseCaches);
    }
}

private boolean isRedirectResponse(int responseCode) {
    return responseCode == HttpURLConnection.HTTP_MOVED_PERM || 
           responseCode == HttpURLConnection.HTTP_MOVED_TEMP ||
           responseCode == HttpURLConnection.HTTP_SEE_OTHER;
}

private boolean handleRedirect(URL aSource, HttpURLConnection httpConnection, int responseCode) 
        throws IOException {
    String newLocation = httpConnection.getHeaderField("Location");
    String message = aSource
            + (responseCode == HttpURLConnection.HTTP_MOVED_PERM ? " permanently" : "") 
            + " moved to " + newLocation;
    log(message, logLevel);
    
    URL newURL = new URL(aSource, newLocation);
    if (!redirectionAllowed(aSource, newURL)) {
        return false;
    }
    
    // Recursive call for the new location
    URLConnection redirectedConnection = openConnection(newURL);
    if (redirectedConnection == null) {
        return false;
    }
    
    return true;
}

private boolean isNotModifiedResponse(HttpURLConnection httpConnection, int responseCode) 
        throws IOException {
    long lastModified = httpConnection.getLastModified();
    return responseCode == HttpURLConnection.HTTP_NOT_MODIFIED
            || (lastModified != 0 && hasTimestamp && timestamp >= lastModified);
}

private URLConnection handleUnauthorizedResponse() {
    String message = "HTTP Authorization failure";
    if (ignoreErrors) {
        log(message, logLevel);
        return null;
    } else {
        throw new BuildException(message);
    }
}