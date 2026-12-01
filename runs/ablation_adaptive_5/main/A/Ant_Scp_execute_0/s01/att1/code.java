public void execute() throws BuildException {
    validateConfiguration();

    try {
        executeTransfer();
    } catch (Exception exception) {
        handleException(exception);
    }
}

private void validateConfiguration() {
    if (toUri == null) {
        throw exactlyOne(TO_ATTRS);
    }
    if (fromUri == null && fileSets == null) {
        throw exactlyOne(FROM_ATTRS, "one or more nested filesets");
    }
}

private void executeTransfer() throws Exception {
    if (isFromRemote && isToRemote) {
        throw new BuildException(
            "Copying from a remote server to a remote server is not supported.");
    }
    if (isFromRemote) {
        download(fromUri, toUri);
        return;
    }
    if (isToRemote) {
        uploadToRemote();
        return;
    }

    throw new BuildException(
        "'todir' and 'file' attributes must have syntax like the following: "
            + "user:password@host:/path");
}

private void uploadToRemote() throws Exception {
    if (fileSets != null) {
        upload(fileSets, toUri);
    } else {
        upload(fromUri, toUri);
    }
}

private void handleException(Exception exception) throws BuildException {
    if (!getFailonerror()) {
        log("Caught exception: " + exception.getMessage(), Project.MSG_ERR);
        return;
    }

    if (exception instanceof BuildException) {
        BuildException buildException = (BuildException) exception;
        if (buildException.getLocation() == null) {
            buildException.setLocation(getLocation());
        }
        throw buildException;
    }

    throw new BuildException(exception);
}