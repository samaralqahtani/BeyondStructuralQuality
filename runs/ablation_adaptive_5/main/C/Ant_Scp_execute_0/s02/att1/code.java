public void execute() throws BuildException {
    validateConfiguration();

    try {
        executeTransfer();
    } catch (Exception e) {
        handleTransferFailure(e);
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

private void executeTransfer() throws IOException, JSchException {
    if (isFromRemote) {
        executeRemoteSourceTransfer();
    } else {
        executeLocalSourceTransfer();
    }
}

private void executeRemoteSourceTransfer()
        throws IOException, JSchException {
    if (isToRemote) {
        throw new BuildException(
            "Copying from a remote server to a remote server is not supported.");
    }
    download(fromUri, toUri);
}

private void executeLocalSourceTransfer()
        throws IOException, JSchException {
    if (!isToRemote) {
        throw new BuildException(
            "'todir' and 'file' attributes must have syntax like the following: "
            + "user:password@host:/path");
    }

    if (fileSets != null) {
        upload(fileSets, toUri);
    } else {
        upload(fromUri, toUri);
    }
}

private void handleTransferFailure(Exception exception)
        throws BuildException {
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