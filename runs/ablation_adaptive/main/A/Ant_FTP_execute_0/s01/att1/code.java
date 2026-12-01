public void execute() throws BuildException {
    checkAttributes();
    FTPClient ftp = setupFTPClient();

    try {
        loginToFTP(ftp);
        setFileType(ftp);
        setPassiveMode(ftp);
        executeInitialCommand(ftp);
        setUmask(ftp);
        performAction(ftp);
    } catch (IOException ex) {
        throw new BuildException("error during FTP transfer: " + ex, ex);
    } finally {
        disconnectFTP(ftp);
    }
}

private FTPClient setupFTPClient() throws BuildException {
    log("Opening FTP connection to " + server, Project.MSG_VERBOSE);

    FTPClient ftp = new FTPClient();
    if (this.isConfigurationSet) {
        ftp = FTPConfigurator.configure(ftp, this);
    }

    ftp.setRemoteVerificationEnabled(enableRemoteVerification);
    ftp.connect(server, port);
    checkFTPReply(ftp, "FTP connection failed: ");

    log("connected", Project.MSG_VERBOSE);

    return ftp;
}

private void loginToFTP(FTPClient ftp) throws BuildException {
    log("logging in to FTP server", Project.MSG_VERBOSE);

    boolean loginSuccess = (this.account != null) ? ftp.login(userid, password, account) : ftp.login(userid, password);
    if (!loginSuccess) {
        throw new BuildException("Could not login to FTP server");
    }

    log("login succeeded", Project.MSG_VERBOSE);
}

private void setFileType(FTPClient ftp) throws BuildException {
    int fileType = binary ? org.apache.commons.net.ftp.FTP.BINARY_FILE_TYPE : org.apache.commons.net.ftp.FTP.ASCII_FILE_TYPE;
    ftp.setFileType(fileType);
    checkFTPReply(ftp, "could not set transfer type: ");
}

private void setPassiveMode(FTPClient ftp) throws BuildException {
    if (passive) {
        log("entering passive mode", Project.MSG_VERBOSE);
        ftp.enterLocalPassiveMode();
        checkFTPReply(ftp, "could not enter into passive mode: ");
    }
}

private void executeInitialCommand(FTPClient ftp) throws IOException {
    if (this.initialSiteCommand != null) {
        executeRetryableCommand(ftp, "initial site command: " + this.initialSiteCommand, this.initialSiteCommand);
    }
}

private void setUmask(FTPClient ftp) throws IOException {
    if (umask != null) {
        executeRetryableCommand(ftp, "umask " + umask, "umask " + umask);
    }
}

private void performAction(FTPClient ftp) throws IOException, BuildException {
    if (action == MK_DIR) {
        executeRetryableCommand(ftp, remotedir, remotedir);
    } else if (action == SITE_CMD) {
        executeRetryableCommand(ftp, "Site Command: " + this.siteCommand, this.siteCommand);
    } else {
        changeRemoteDirectory(ftp);
        transferFiles(ftp);
    }
}

private void executeRetryableCommand(FTPClient ftp, String command, String logMessage) throws IOException {
    RetryHandler h = new RetryHandler(this.retriesAllowed, this);
    executeRetryable(h, () -> doSiteCommand(ftp, command), logMessage);
}

private void changeRemoteDirectory(FTPClient ftp) throws IOException, BuildException {
    if (remotedir != null) {
        log("changing the remote directory to " + remotedir, Project.MSG_VERBOSE);
        ftp.changeWorkingDirectory(remotedir);
        checkFTPReply(ftp, "could not change remote directory: ");
    }

    if (newerOnly && timeDiffAuto) {
        timeDiffMillis = getTimeDiff(ftp);
    }

    log(ACTION_STRS[action] + " " + ACTION_TARGET_STRS[action]);
}

private void disconnectFTP(FTPClient ftp) {
    if (ftp != null && ftp.isConnected()) {
        try {
            log("disconnecting", Project.MSG_VERBOSE);
            ftp.logout();
            ftp.disconnect();
        } catch (IOException ex) {
            // ignore it
        }
    }
}

private void checkFTPReply(FTPClient ftp, String errorMessage) throws BuildException {
    if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
        throw new BuildException(errorMessage + ftp.getReplyString());
    }
}