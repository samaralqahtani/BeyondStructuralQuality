/**
public void execute() throws BuildException {
    validateUris();

    try {
        if (isFromRemote && !isToRemote) {
            handleDownload();
        } else if (!isFromRemote && isToRemote) {
            handleUpload();
        } else if (isFromRemote && isToRemote) {
            throwUnsupportedRemoteToRemote();
        } else {
            throwInvalidLocalToLocal();
        }
    } catch (Exception e) {
        handleExecutionException(e);
    }
}

private void validateUris() throws BuildException {
    if (toUri == null) {
        throw exactlyOne(TO_ATTRS);
    }
    if (fromUri == null && fileSets == null) {
        throw exactlyOne(FROM_ATTRS, "one or more nested filesets");
    }
}

private void handleDownload() throws JSchException, IOException {
    download(fromUri, toUri);
}

private void handleUpload() throws IOException, JSchException {
    if (fileSets != null) {
        upload(fileSets, toUri);
    } else {
        upload(fromUri, toUri);
    }
}

private void throwUnsupportedRemoteToRemote() throws BuildException {
    throw new BuildException("Copying from a remote server to a remote server is not supported.");
}

private void throwInvalidLocalToLocal() throws BuildException {
    throw new BuildException("'todir' and 'file' attributes must have syntax like the following: user:password@host:/path");
}

private void handleExecutionException(Exception e) throws BuildException {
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