public void execute() throws BuildException {
    validateUri();
    try {
        processUri();
    } catch (Exception e) {
        handleException(e);
    }
}

private void validateUri() throws BuildException {
    if (toUri == null) {
        throw exactlyOne(TO_ATTRS);
    }
    if (fromUri == null && fileSets == null) {
        throw exactlyOne(FROM_ATTRS, "one or more nested filesets");
    }
}

private void processUri() throws BuildException {
    if (isFromRemote && !isToRemote) {
        download(fromUri, toUri);
    } else if (!isFromRemote && isToRemote) {
        uploadUri();
    } else {
        throwUnsupportedOperationException();
    }
}

private void uploadUri() {
    if (fileSets != null) {
        upload(fileSets, toUri);
    } else {
        upload(fromUri, toUri);
    }
}

private void throwUnsupportedOperationException() throws BuildException {
    if (isFromRemote && isToRemote) {
        throw new BuildException("Copying from a remote server to a remote server is not supported.");
    } else {
        throw new BuildException("'todir' and 'file' attributes "
                + "must have syntax like the following: "
                + "user:password@host:/path");
    }
}

private void handleException(Exception e) throws BuildException {
    if (getFailonerror()) {
        if (e instanceof BuildException) {
            BuildException be = (BuildException) e;
            if (be.getLocation() == null) {
                be.setLocation(getLocation());
            }
            throw be;
        } else {
            throw new BuildException(e);
        }
    } else {
        log("Caught exception: " + e.getMessage(), Project.MSG_ERR);
    }
}