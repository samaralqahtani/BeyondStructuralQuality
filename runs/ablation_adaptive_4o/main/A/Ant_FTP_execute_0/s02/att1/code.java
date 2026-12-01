public void execute() throws BuildException {
    checkAttributes();

    FTPClient ftp = null;

    try {
        ftp = initializeFTPConnection();
        loginToFTPServer(ftp);
        configureTransferSettings(ftp);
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

    boolean loginSuccessful = (this.account != null)
            ? ftp.login(userid, password, account)
            : ftp.login(userid, password);

    if (!loginSuccessful) {
        throw new BuildException("Could not login to FTP server");
    }

    log("Login succeeded", Project.MSG_VERBOSE);
}

private void configureTransferSettings(FTPClient ftp) throws IOException, BuildException {
    setTransferType(ftp);
    if (passive) {
        enterPassiveMode(ftp);
    }
}

private void setTransferType(FTPClient ftp) throws IOException, BuildException {
    int fileType = binary ? org.apache.commons.net.ftp.FTP.BINARY_FILE_TYPE : org.apache.commons.net.ftp.FTP.ASCII_FILE_TYPE;
    ftp.setFileType(fileType);

    if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
        throw new BuildException("Could not set transfer type: " + ftp.getReplyString());
    }
}

private void enterPassiveMode(FTPClient ftp) throws IOException, BuildException {
    log("Entering passive mode", Project.MSG_VERBOSE);
    ftp.enterLocalPassiveMode();

    if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
        throw new BuildException("Could not enter into passive mode: " + ftp.getReplyString());
    }
}

private void executeInitialCommands(FTPClient ftp) throws IOException {
    executeRetryableCommand(ftp, this.initialSiteCommand, "initial site command: " + this.initialSiteCommand);
    executeRetryableCommand(ftp, umask != null ? "umask " + umask : null, "umask " + umask);
}

private void executeRetryableCommand(FTPClient ftp, String command, String logMessage) throws IOException {
    if (command != null) {
        RetryHandler handler = new RetryHandler(this.retriesAllowed, this);
        executeRetryable(handler, () -> doSiteCommand(ftp, command), logMessage);
    }
}

private void performAction(FTPClient ftp) throws IOException, BuildException {
    switch (action) {
        case MK_DIR:
            executeRetryableCommand(ftp, remotedir, remotedir);
            break;
        case SITE_CMD:
            executeRetryableCommand(ftp, this.siteCommand, "Site Command: " + this.siteCommand);
            break;
        default:
            handleDefaultAction(ftp);
            break;
    }
}

private void handleDefaultAction(FTPClient ftp) throws IOException, BuildException {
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

private void disconnectFTP(FTPClient ftp) {
    if (ftp != null && ftp.isConnected()) {
        try {
            log("Disconnecting", Project.MSG_VERBOSE);
            ftp.logout();
            ftp.disconnect();
        } catch (IOException ex) {
            // Ignore exceptions during disconnect
        }
    }
}