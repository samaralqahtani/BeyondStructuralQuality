return true;
        }

        private URLConnection openConnection(URL aSource) throws IOException {
            URLConnection connection = setupConnection(aSource);
            
            try {
                connection.connect();
            } catch (NullPointerException e) {
                throw new BuildException("Failed to parse " + source.toString(), e);
            }

            return handleResponse(connection, aSource);
        }

        private URLConnection setupConnection(URL aSource) throws IOException {
            URLConnection connection = aSource.openConnection();
            
            if (hasTimestamp) {
                connection.setIfModifiedSince(timestamp);
            }
            
            setupAuthentication(connection);
            setupHttpProperties(connection);
            
            return connection;
        }

        private void setupAuthentication(URLConnection connection) {
            if (uname != null || pword != null) {
                String up = uname + ":" + pword;
                Base64Converter encoder = new Base64Converter();
                String encoding = encoder.encode(up.getBytes());
                connection.setRequestProperty("Authorization", "Basic " + encoding);
            }
        }

        private void setupHttpProperties(URLConnection connection) {
            if (connection instanceof HttpURLConnection) {
                HttpURLConnection httpConnection = (HttpURLConnection) connection;
                httpConnection.setInstanceFollowRedirects(false);
                httpConnection.setUseCaches(httpUseCaches);
            }
        }

        private URLConnection handleResponse(URLConnection connection, URL aSource) throws IOException {
            if (!(connection instanceof HttpURLConnection)) {
                return connection;
            }

            HttpURLConnection httpConnection = (HttpURLConnection) connection;
            int responseCode = httpConnection.getResponseCode();

            if (isRedirectResponse(responseCode)) {
                return handleRedirect(httpConnection, aSource, responseCode);
            }

            if (isNotModifiedResponse(httpConnection, responseCode)) {
                log("Not modified - so not downloaded", logLevel);
                return null;
            }

            if (isUnauthorizedResponse(responseCode)) {
                return handleUnauthorizedResponse();
            }

            return connection;
        }

        private boolean isRedirectResponse(int responseCode) {
            return responseCode == HttpURLConnection.HTTP_MOVED_PERM ||
                   responseCode == HttpURLConnection.HTTP_MOVED_TEMP ||
                   responseCode == HttpURLConnection.HTTP_SEE_OTHER;
        }

        private URLConnection handleRedirect(HttpURLConnection httpConnection, URL aSource, int responseCode) throws IOException {
            String newLocation = httpConnection.getHeaderField("Location");
            String redirectType = (responseCode == HttpURLConnection.HTTP_MOVED_PERM) ? " permanently" : "";
            String message = aSource + redirectType + " moved to " + newLocation;
            log(message, logLevel);
            
            URL newURL = new URL(aSource, newLocation);
            if (!redirectionAllowed(aSource, newURL)) {
                return null;
            }
            
            return openConnection(newURL);
        }

        private boolean isNotModifiedResponse(HttpURLConnection httpConnection, int responseCode) {
            long lastModified = httpConnection.getLastModified();
            return responseCode == HttpURLConnection.HTTP_NOT_MODIFIED ||
                   (lastModified != 0 && hasTimestamp && timestamp >= lastModified);
        }

        private boolean isUnauthorizedResponse(int responseCode) {
            return responseCode == HttpURLConnection.HTTP_UNAUTHORIZED;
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