private URLConnection openConnection(URL aSource) throws IOException {
    // set up the URL connection
    URLConnection connection = aSource.openConnection();
    
    // configure connection headers
    configureConnectionHeaders(connection, aSource);
    
    // connect to the remote site (may take some time)
    try {
        connection.connect();
    } catch (NullPointerException e) {
        //bad URLs can trigger NPEs in some JVMs
        throw new BuildException("Failed to parse " + source.toString(), e);
    }

    // Handle HTTP-specific responses
    if (connection instanceof HttpURLConnection) {
        HttpURLConnection httpConnection = (HttpURLConnection) connection;
        
        // Handle redirects
        URLConnection redirectConnection = handleHttpRedirects(aSource, httpConnection);
        if (redirectConnection != null) {
            return redirectConnection;
        }
        
        // Check if not modified
        if (isNotModified(httpConnection)) {
            log("Not modified - so not downloaded", logLevel);
            return null;
        }
        
        // Handle authorization failures
        if (handleAuthorizationFailure(httpConnection)) {
            return null;
        }
    }

    // REVISIT: at this point even non HTTP connections may
    // support the if-modified-since behaviour -we just check
    // the date of the content and skip the write if it is not
    // newer. Some protocols (FTP) don't include dates, of
    // course.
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

private URLConnection handleHttpRedirects(URL aSource, HttpURLConnection httpConnection) throws IOException {
    int responseCode = httpConnection.getResponseCode();
    if (responseCode == HttpURLConnection.HTTP_MOVED_PERM || 
        responseCode == HttpURLConnection.HTTP_MOVED_TEMP ||
        responseCode == HttpURLConnection.HTTP_SEE_OTHER) {
        
        String newLocation = httpConnection.getHeaderField("Location");
        String message = aSource
                + (responseCode == HttpURLConnection.HTTP_MOVED_PERM ? " permanently" : "") 
                + " moved to " + newLocation;
        log(message, logLevel);
        
        URL newURL = new URL(aSource, newLocation);
        if (!redirectionAllowed(aSource, newURL)) {
            return null;
        }
        
        return openConnection(newURL);
    }
    return null;
}

private boolean isNotModified(HttpURLConnection httpConnection) throws IOException {
    int responseCode = httpConnection.getResponseCode();
    long lastModified = httpConnection.getLastModified();
    return responseCode == HttpURLConnection.HTTP_NOT_MODIFIED
            || (lastModified != 0 && hasTimestamp && timestamp >= lastModified);
}

private boolean handleAuthorizationFailure(HttpURLConnection httpConnection) {
    try {
        if (httpConnection.getResponseCode() == HttpURLConnection.HTTP_UNAUTHORIZED) {
            String message = "HTTP Authorization failure";
            if (ignoreErrors) {
                log(message, logLevel);
                return true;
            } else {
                throw new BuildException(message);
            }
        }
    } catch (IOException e) {
        // If we can't get the response code, treat as authorization failure
        if (ignoreErrors) {
            log("HTTP Authorization failure", logLevel);
            return true;
        } else {
            throw new BuildException("HTTP Authorization failure", e);
        }
    }
    return false;
}