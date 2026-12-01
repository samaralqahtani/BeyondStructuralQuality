public void execute() throws BuildException {
    checkAttributes();
    FTPClient ftp = null;

    try {
        log("Opening FTP connection to " + server, Project.MSG_VERBOSE);
        ftp = setupFTPClient();

        log("connected", Project.MSG_VERBOSE);
        log("logging in to FTP server", Project.MSG_VERBOSE);
        loginToFTP(ftp);

        log("login succeeded", Project.MSG_VERBOSE);
        setTransferType(ftp);
        setPassiveMode(ftp);
        executeInitialCommand(ftp);
        setUmask(ftp);

        if (action == MK_DIR) {
            createRemoteDir(ftp);
        } else if (action == SITE_CMD) {
            executeSiteCommand(ftp);
        } else {
            changeWorkingDirectory(ftp);
            log(ACTION_STRS[action] + " " + ACTION_TARGET_STRS[action]);
            transferFiles(ftp);
        }

    } catch (IOException ex) {
        throw new BuildException("error during FTP transfer: " + ex, ex);
    } finally {
        disconnectFTP(ftp);
    }
}

private FTPClient setupFTPClient() throws IOException, BuildException {
    FTPClient ftp = new FTPClient();
    if (this.isConfigurationSet) {
        ftp = FTPConfigurator.configure(ftp, this);
    }

    ftp.setRemoteVerificationEnabled(enableRemoteVerification);
    ftp.connect(server, port);
    if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
        throw new BuildException("FTP connection failed: " + ftp.getReplyString());
    }
    return ftp;
}

private void loginToFTP(FTPClient ftp) throws IOException, BuildException {
    if ((this.account != null && !ftp.login(userid, password, account))
        || (this.account == null && !ftp.login(userid, password))) {
        throw new BuildException("Could not login to FTP server");
    }
}

private void setTransferType(FTPClient ftp) throws IOException, BuildException {
    if (binary) {
        ftp.setFileType(org.apache.commons.net.ftp.FTP.BINARY_FILE_TYPE);
    } else {
        ftp.setFileType(org.apache.commons.net.ftp.FTP.ASCII_FILE_TYPE);
    }
    if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
        throw new BuildException("could not set transfer type: " + ftp.getReplyString());
    }
}

private void setPassiveMode(FTPClient ftp) throws IOException, BuildException {
    if (passive) {
        log("entering passive mode", Project.MSG_VERBOSE);
        ftp.enterLocalPassiveMode();
        if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
            throw new BuildException("could not enter into passive mode: " + ftp.getReplyString());
        }
    }
}

private void executeInitialCommand(FTPClient ftp) throws IOException {
    if (this.initialSiteCommand != null) {
        RetryHandler h = new RetryHandler(this.retriesAllowed, this);
        executeRetryable(h, () -> doSiteCommand(ftp, FTP.this.initialSiteCommand), "initial site command: " + this.initialSiteCommand);
    }
}

private void setUmask(FTPClient ftp) throws IOException {
    if (umask != null) {
        RetryHandler h = new RetryHandler(this.retriesAllowed, this);
        executeRetryable(h, () -> doSiteCommand(ftp, "umask " + umask), "umask " + umask);
    }
}

private void createRemoteDir(FTPClient ftp) throws IOException {
    RetryHandler h = new RetryHandler(this.retriesAllowed, this);
    executeRetryable(h, () -> makeRemoteDir(ftp, remotedir), remotedir);
}

private void executeSiteCommand(FTPClient ftp) throws IOException {
    RetryHandler h = new RetryHandler(this.retriesAllowed, this);
    executeRetryable(h, () -> doSiteCommand(ftp, FTP.this.siteCommand), "Site Command: " + this.siteCommand);
}

private void changeWorkingDirectory(FTPClient ftp) throws IOException, BuildException {
    if (remotedir != null) {
        log("changing the remote directory to " + remotedir, Project.MSG_VERBOSE);
        ftp.changeWorkingDirectory(remotedir);
        if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
            throw new BuildException("could not change remote directory: " + ftp.getReplyString());
        }
    }
    if (newerOnly && timeDiffAuto) {
        timeDiffMillis = getTimeDiff(ftp);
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