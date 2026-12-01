public void execute() throws BuildException {
    checkAttributes();
    FTPClient ftp = null;

    try {
        ftp = setupFTPClient();
        loginToFTP(ftp);
        setupTransferMode(ftp);
        enterPassiveModeIfRequired(ftp);
        executeInitialCommandIfRequired(ftp);
        setUmaskIfRequired(ftp);
        performAction(ftp);
    } catch (IOException ex) {
        throw new BuildException("error during FTP transfer: " + ex, ex);
    } finally {
        disconnectFTP(ftp);
    }
}

private FTPClient setupFTPClient() throws IOException {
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
    log("connected", Project.MSG_VERBOSE);
    return ftp;
}

private void loginToFTP(FTPClient ftp) throws IOException {
    log("logging in to FTP server", Project.MSG_VERBOSE);
    if ((this.account != null && !ftp.login(userid, password, account))
            || (this.account == null && !ftp.login(userid, password))) {
        throw new BuildException("Could not login to FTP server");
    }
    log("login succeeded", Project.MSG_VERBOSE);
}

private void setupTransferMode(FTPClient ftp) throws IOException {
    if (binary) {
        ftp.setFileType(org.apache.commons.net.ftp.FTP.BINARY_FILE_TYPE);
    } else {
        ftp.setFileType(org.apache.commons.net.ftp.FTP.ASCII_FILE_TYPE);
    }
    if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
        throw new BuildException("could not set transfer type: " + ftp.getReplyString());
    }
}

private void enterPassiveModeIfRequired(FTPClient ftp) throws IOException {
    if (passive) {
        log("entering passive mode", Project.MSG_VERBOSE);
        ftp.enterLocalPassiveMode();
        if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
            throw new BuildException("could not enter into passive mode: " + ftp.getReplyString());
        }
    }
}

private void executeInitialCommandIfRequired(FTPClient ftp) throws IOException {
    if (this.initialSiteCommand != null) {
        executeRetryableCommand(ftp, this.initialSiteCommand, "initial site command: " + this.initialSiteCommand);
    }
}

private void setUmaskIfRequired(FTPClient ftp) throws IOException {
    if (umask != null) {
        executeRetryableCommand(ftp, "umask " + umask, "umask " + umask);
    }
}

private void executeRetryableCommand(FTPClient ftp, final String command, final String logMessage) throws IOException {
    RetryHandler h = new RetryHandler(this.retriesAllowed, this);
    final FTPClient lftp = ftp;
    executeRetryable(h, new Retryable() {
        public void execute() throws IOException {
            doSiteCommand(lftp, command);
        }
    }, logMessage);
}

private void performAction(FTPClient ftp) throws IOException, BuildException {
    if (action == MK_DIR) {
        executeRetryableCommand(ftp, remotedir, remotedir);
    } else if (action == SITE_CMD) {
        executeRetryableCommand(ftp, this.siteCommand, "Site Command: " + this.siteCommand);
    } else {
        changeWorkingDirectoryIfRequired(ftp);
        if (newerOnly && timeDiffAuto) {
            timeDiffMillis = getTimeDiff(ftp);
        }
        log(ACTION_STRS[action] + " " + ACTION_TARGET_STRS[action]);
        transferFiles(ftp);
    }
}

private void changeWorkingDirectoryIfRequired(FTPClient ftp) throws IOException {
    if (remotedir != null) {
        log("changing the remote directory to " + remotedir, Project.MSG_VERBOSE);
        ftp.changeWorkingDirectory(remotedir);
        if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
            throw new BuildException("could not change remote directory: " + ftp.getReplyString());
        }
    }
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