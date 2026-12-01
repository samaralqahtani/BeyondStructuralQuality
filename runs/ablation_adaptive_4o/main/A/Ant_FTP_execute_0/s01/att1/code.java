public void execute() throws BuildException {
    checkAttributes();

    FTPClient ftp = null;

    try {
        ftp = initializeFTPConnection();
        loginToFTPServer(ftp);
        configureFTPTransferMode(ftp);
        handlePassiveMode(ftp);
        executeInitialCommands(ftp);
        performAction(ftp);
    } catch (IOException ex) {
        throw new BuildException("Error during FTP transfer: " + ex, ex);
    } finally {
        disconnectFTP(ftp);
    }
}

private FTPClient initializeFTPConnection() throws IOException, BuildException {
    log("Opening FTP connection to " + server, Project.MSG_VERBOSE);

    FTPClient ftp = new FTPClient();
    if (this.isConfigurationSet) {
        ftp = FTPConfigurator.configure(ftp, this);
    }

    ftp.setRemoteVerificationEnabled(enableRemoteVerification);
    ftp.connect(server, port);

    if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
        throw new BuildException("FTP connection failed: " + ftp.getReplyString());
    }

    log("Connected", Project.MSG_VERBOSE);
    return ftp;
}

private void loginToFTPServer(FTPClient ftp) throws IOException, BuildException {
    log("Logging in to FTP server", Project.MSG_VERBOSE);

    boolean loginSuccess = (this.account != null) 
        ? ftp.login(userid, password, account) 
        : ftp.login(userid, password);

    if (!loginSuccess) {
        throw new BuildException("Could not login to FTP server");
    }

    log("Login succeeded", Project.MSG_VERBOSE);
}

private void configureFTPTransferMode(FTPClient ftp) throws IOException, BuildException {
    int fileType = binary ? org.apache.commons.net.ftp.FTP.BINARY_FILE_TYPE : org.apache.commons.net.ftp.FTP.ASCII_FILE_TYPE;
    ftp.setFileType(fileType);

    if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
        throw new BuildException("Could not set transfer type: " + ftp.getReplyString());
    }
}

private void handlePassiveMode(FTPClient ftp) throws IOException, BuildException {
    if (passive) {
        log("Entering passive mode", Project.MSG_VERBOSE);
        ftp.enterLocalPassiveMode();

        if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
            throw new BuildException("Could not enter into passive mode: " + ftp.getReplyString());
        }
    }
}

private void executeInitialCommands(FTPClient ftp) throws IOException {
    if (this.initialSiteCommand != null) {
        executeRetryableCommand(ftp, this.initialSiteCommand, "Initial site command: " + this.initialSiteCommand);
    }

    if (umask != null) {
        executeRetryableCommand(ftp, "umask " + umask, "Umask " + umask);
    }
}

private void performAction(FTPClient ftp) throws IOException, BuildException {
    if (action == MK_DIR) {
        executeRetryableCommand(ftp, () -> makeRemoteDir(ftp, remotedir), remotedir);
    } else if (action == SITE_CMD) {
        executeRetryableCommand(ftp, () -> doSiteCommand(ftp, this.siteCommand), "Site Command: " + this.siteCommand);
    } else {
        handleFileTransfer(ftp);
    }
}

private void handleFileTransfer(FTPClient ftp) throws IOException, BuildException {
    if (remotedir != null) {
        log("Changing the remote directory to " + remotedir, Project.MSG_VERBOSE);
        ftp.changeWorkingDirectory(remotedir);

        if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
            throw new BuildException("Could not change remote directory: " + ftp.getReplyString());
        }
    }

    if (newerOnly && timeDiffAuto) {
        timeDiffMillis = getTimeDiff(ftp);
    }

    log(ACTION_STRS[action] + " " + ACTION_TARGET_STRS[action]);
    transferFiles(ftp);
}

private void executeRetryableCommand(FTPClient ftp, String command, String description) throws IOException {
    RetryHandler handler = new RetryHandler(this.retriesAllowed, this);
    executeRetryable(handler, () -> doSiteCommand(ftp, command), description);
}

private void executeRetryableCommand(FTPClient ftp, Retryable retryable, String description) throws IOException {
    RetryHandler handler = new RetryHandler(this.retriesAllowed, this);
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