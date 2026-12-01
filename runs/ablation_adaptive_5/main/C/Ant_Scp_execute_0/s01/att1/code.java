public void execute() throws BuildException {
    validateSourceAndDestination();

    try {
        executeCopy();
    } catch (Exception e) {
        handleException(e);
    }
}

private void validateSourceAndDestination() {
    if (toUri == null) {
        throw exactlyOne(TO_ATTRS);
    }
    if (fromUri == null && fileSets == null) {
        throw exactlyOne(FROM_ATTRS, "one or more nested filesets");
    }
}

private void executeCopy() throws IOException, JSchException {
    if (isFromRemote) {
        copyFromRemote();
    } else {
        copyFromLocal();
    }
}

private void copyFromRemote() throws IOException, JSchException {
    if (isToRemote) {
        throw new BuildException(
            "Copying from a remote server to a remote server is not supported.");
    }
    download(fromUri, toUri);
}

private void copyFromLocal() throws IOException, JSchException {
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

private void handleException(Exception e) throws BuildException {
    if (!getFailonerror()) {
        log("Caught exception: " + e.getMessage(), Project.MSG_ERR);
        return;
    }

    if (e instanceof BuildException) {
        BuildException buildException = (BuildException) e;
        if (buildException.getLocation() == null) {
            buildException.setLocation(getLocation());
        }
        throw buildException;
    }

    throw new BuildException(e);
}