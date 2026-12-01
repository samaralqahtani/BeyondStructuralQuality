public void execute() throws BuildException {
    validateToUri();
    validateFromUriOrFileSets();
    try {
        performActionBasedOnUri();
    } catch (Exception e) {
        handleException(e);
    }
}

private void validateToUri() throws BuildException {
    if (toUri == null) {
        throw exactlyOne(TO_ATTRS);
    }
}

private void validateFromUriOrFileSets() throws BuildException {
    if (fromUri == null && fileSets == null) {
        throw exactlyOne(FROM_ATTRS, "one or more nested filesets");
    }
}

private void performActionBasedOnUri() throws IOException, JSchException, BuildException {
    if (isFromRemote && !isToRemote) {
        download(fromUri, toUri);
    } else if (!isFromRemote && isToRemote) {
        uploadData();
    } else {
        throwUnsupportedOperationException();
    }
}

private void uploadData() throws IOException, JSchException {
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
        throw new BuildException("'todir' and 'file' attributes must have syntax like the following: user:password@host:/path");
    }
}

private void handleException(Exception e) throws BuildException {
    if (getFailonerror()) {
        if(e instanceof BuildException) {
            BuildException be = (BuildException) e;
            if(be.getLocation() == null) {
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