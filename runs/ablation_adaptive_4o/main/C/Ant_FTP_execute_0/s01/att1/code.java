public void execute() throws BuildException {
    checkAttributes();

    FTPClient ftp = null;

    try {
        ftp = initializeFTPConnection();

        if (binary) {
            setTransferType(ftp, org.apache.commons.net.ftp.FTP.BINARY_FILE_TYPE, "binary");
        } else {
            setTransferType(ftp, org.apache.commons.net.ftp.FTP.ASCII_FILE_TYPE, "ASCII");
        }

        if (passive) {
            enterPassiveMode(ftp);
        }

        executeInitialCommands(ftp);

        switch (action) {
            case MK_DIR:
                executeMkDir(ftp);
                break;
            case SITE_CMD:
                executeSiteCommand(ftp);
                break;
            default:
                handleDefaultActions(ftp);
                break;
        }
    } catch (IOException ex) {
        throw new BuildException("Error during FTP transfer: " + ex, ex);
    } finally {
        disconnectFTP(ftp);
    }
}

private FTPClient initializeFTPConnection() throws IOException, BuildException {
    log("Opening FTP connection to " + server, Project.MSG_VERBOSE);

    FTPClient ftp = new FTPClient();
    if (isConfigurationSet) {
        ftp = FTPConfigurator.configure(ftp, this);
    }

    ftp.setRemoteVerificationEnabled(enableRemoteVerification);
    ftp.connect(server, port);

    if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
        throw new BuildException("FTP connection failed: " + ftp.getReplyString());
    }

    log("Connected", Project.MSG_VERBOSE);
    log("Logging in to FTP server", Project.MSG_VERBOSE);

    if ((account != null && !ftp.login(userid, password, account)) ||
        (account == null && !ftp.login(userid, password))) {
        throw new BuildException("Could not login to FTP server");
    }

    log("Login succeeded", Project.MSG_VERBOSE);
    return ftp;
}

private void setTransferType(FTPClient ftp, int fileType, String typeName) throws IOException, BuildException {
    ftp.setFileType(fileType);
    if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
        throw new BuildException("Could not set transfer type (" + typeName + "): " + ftp.getReplyString());
    }
}

private void enterPassiveMode(FTPClient ftp) throws IOException, BuildException {
    log("Entering passive mode", Project.MSG_VERBOSE);
    ftp.enterLocalPassiveMode();
    if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
        throw new BuildException("Could not enter passive mode: " + ftp.getReplyString());
    }
}

private void executeInitialCommands(FTPClient ftp) throws IOException, BuildException {
    if (initialSiteCommand != null) {
        executeRetryableCommand(ftp, initialSiteCommand, "initial site command");
    }

    if (umask != null) {
        executeRetryableCommand(ftp, "umask " + umask, "umask " + umask);
    }
}

private void executeMkDir(FTPClient ftp) throws IOException, BuildException {
    executeRetryableCommand(ftp, remotedir, () -> makeRemoteDir(ftp, remotedir));
}

private void executeSiteCommand(FTPClient ftp) throws IOException, BuildException {
    executeRetryableCommand(ftp, siteCommand, () -> doSiteCommand(ftp, siteCommand));
}

private void handleDefaultActions(FTPClient ftp) throws IOException, BuildException {
    if (remotedir != null) {
        changeRemoteDirectory(ftp, remotedir);
    }

    if (newerOnly && timeDiffAuto) {
        timeDiffMillis = getTimeDiff(ftp);
    }

    log(ACTION_STRS[action] + " " + ACTION_TARGET_STRS[action]);
    transferFiles(ftp);
}

private void changeRemoteDirectory(FTPClient ftp, String directory) throws IOException, BuildException {
    log("Changing the remote directory to " + directory, Project.MSG_VERBOSE);
    ftp.changeWorkingDirectory(directory);
    if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
        throw new BuildException("Could not change remote directory: " + ftp.getReplyString());
    }
}

private void executeRetryableCommand(FTPClient ftp, String command, String description) throws IOException, BuildException {
    RetryHandler handler = new RetryHandler(retriesAllowed, this);
    executeRetryable(handler, () -> doSiteCommand(ftp, command), description);
}

private void executeRetryableCommand(FTPClient ftp, String description, Retryable retryable) throws IOException, BuildException {
    RetryHandler handler = new RetryHandler(retriesAllowed, this);
    executeRetryable(handler, retryable, description);
}

private void disconnectFTP(FTPClient ftp) {
    if (ftp != null && ftp.isConnected()) {
        try {
            log("Disconnecting", Project.MSG_VERBOSE);
            ftp.logout();
            ftp.disconnect();
        } catch (IOException ex) {
            // Ignore
        }
    }
}