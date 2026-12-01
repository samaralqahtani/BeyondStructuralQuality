private URLConnection openConnection(URL aSource) throws IOException {
    // set up the URL connection
    URLConnection connection = aSource.openConnection();
    
    // modify the headers
    setupConnectionHeaders(connection, aSource);
    
    // connect to the remote site (may take some time)
    try {
        connection.connect();
    } catch (NullPointerException e) {
        //bad URLs can trigger NPEs in some JVMs
        throw new BuildException("Failed to parse " + source.toString(), e);
    }

    // Handle HTTP specific responses
    if (connection instanceof HttpURLConnection) {
        HttpURLConnection httpConnection = (HttpURLConnection) connection;
        int responseCode = httpConnection.getResponseCode();
        
        // Handle redirects
        if (isRedirectResponse(responseCode)) {
            return handleRedirect(aSource, httpConnection, responseCode);
        }
        
        // Handle not modified response
        if (isNotModifiedResponse(httpConnection, responseCode)) {
            log("Not modified - so not downloaded", logLevel);
            return null;
        }
        
        // Handle unauthorized response
        if (responseCode == HttpURLConnection.HTTP_UNAUTHORIZED) {
            return handleUnauthorizedResponse();
        }
    }

    //REVISIT: at this point even non HTTP connections may
    //support the if-modified-since behaviour -we just check
    //the date of the content and skip the write if it is not
    //newer. Some protocols (FTP) don't include dates, of
    //course.
    return connection;
}

private void setupConnectionHeaders(URLConnection connection, URL aSource) throws IOException {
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

private boolean isNotModifiedResponse(HttpURLConnection httpConnection, int responseCode) {
    long lastModified = httpConnection.getLastModified();
    return responseCode == HttpURLConnection.HTTP_NOT_MODIFIED
            || (lastModified != 0 && hasTimestamp && timestamp >= lastModified);
}

private URLConnection handleRedirect(URL aSource, HttpURLConnection httpConnection, int responseCode) 
        throws IOException {
    String newLocation = httpConnection.getHeaderField("Location");
    String message = aSource
            + (responseCode == HttpURLConnection.HTTP_MOVED_PERM ? " permanently"
                    : "") + " moved to " + newLocation;
    log(message, logLevel);
    URL newURL = new URL(aSource, newLocation);
    if (!redirectionAllowed(aSource, newURL)) {
        return null;
    }
    return openConnection(newURL);
}

private URLConnection handleUnauthorizedResponse() throws BuildException {
    String message = "HTTP Authorization failure";
    if (ignoreErrors) {
        log(message, logLevel);
        return null;
    } else {
        throw new BuildException(message);
    }
}