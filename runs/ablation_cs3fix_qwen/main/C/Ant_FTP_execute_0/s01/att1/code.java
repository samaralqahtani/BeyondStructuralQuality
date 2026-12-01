public void execute() throws BuildException {
    checkAttributes();

    FTPClient ftp = null;

    try {
        ftp = establishConnection();
        
        if (this.isConfigurationSet) {
            ftp = FTPConfigurator.configure(ftp, this);
        }

        ftp.setRemoteVerificationEnabled(enableRemoteVerification);
        
        if (!ftp.connect(server, port)) {
            throw new BuildException("FTP connection failed: " + ftp.getReplyString());
        }

        log("connected", Project.MSG_VERBOSE);
        
        if (!loginToServer(ftp)) {
            throw new BuildException("Could not login to FTP server");
        }

        log("login succeeded", Project.MSG_VERBOSE);

        configureTransferType(ftp);
        configurePassiveMode(ftp);
        executeInitialCommands(ftp);
        executeAction(ftp);

    } catch (IOException ex) {
        throw new BuildException("error during FTP transfer: " + ex, ex);
    } finally {
        disconnectFTP(ftp);
    }
}

private FTPClient establishConnection() throws BuildException {
    log("Opening FTP connection to " + server, Project.MSG_VERBOSE);
    return new FTPClient();
}

private boolean loginToServer(FTPClient ftp) throws IOException {
    log("logging in to FTP server", Project.MSG_VERBOSE);
    if (this.account != null) {
        return ftp.login(userid, password, account);
    } else {
        return ftp.login(userid, password);
    }
}

private void configureTransferType(FTPClient ftp) throws IOException, BuildException {
    if (binary) {
        ftp.setFileType(org.apache.commons.net.ftp.FTP.BINARY_FILE_TYPE);
    } else {
        ftp.setFileType(org.apache.commons.net.ftp.FTP.ASCII_FILE_TYPE);
    }
    
    if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
        throw new BuildException("could not set transfer type: " + ftp.getReplyString());
    }
}

private void configurePassiveMode(FTPClient ftp) throws IOException, BuildException {
    if (passive) {
        log("entering passive mode", Project.MSG_VERBOSE);
        ftp.enterLocalPassiveMode();
        if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
            throw new BuildException("could not enter into passive mode: " + ftp.getReplyString());
        }
    }
}

private void executeInitialCommands(FTPClient ftp) throws IOException {
    // Execute initial site command if configured
    if (this.initialSiteCommand != null) {
        RetryHandler h = new RetryHandler(this.retriesAllowed, this);
        final FTPClient lftp = ftp;
        executeRetryable(h, new Retryable() {
            public void execute() throws IOException {
                doSiteCommand(lftp, FTP.this.initialSiteCommand);
            }
        }, "initial site command: " + this.initialSiteCommand);
    }

    // Set umask if configured
    if (umask != null) {
        RetryHandler h = new RetryHandler(this.retriesAllowed, this);
        final FTPClient lftp = ftp;
        executeRetryable(h, new Retryable() {
            public void execute() throws IOException {
                doSiteCommand(lftp, "umask " + umask);
            }
        }, "umask " + umask);
    }
}

private void executeAction(FTPClient ftp) throws IOException, BuildException {
    if (action == MK_DIR) {
        executeMakeDirectory(ftp);
    } else if (action == SITE_CMD) {
        executeSiteCommand(ftp);
    } else {
        executeFileTransfer(ftp);
    }
}

private void executeMakeDirectory(FTPClient ftp) throws IOException {
    RetryHandler h = new RetryHandler(this.retriesAllowed, this);
    final FTPClient lftp = ftp;
    executeRetryable(h, new Retryable() {
        public void execute() throws IOException {
            makeRemoteDir(lftp, remotedir);
        }
    }, remotedir);
}

private void executeSiteCommand(FTPClient ftp) throws IOException {
    RetryHandler h = new RetryHandler(this.retriesAllowed, this);
    final FTPClient lftp = ftp;
    executeRetryable(h, new Retryable() {
        public void execute() throws IOException {
            doSiteCommand(lftp, FTP.this.siteCommand);
        }
    }, "Site Command: " + this.siteCommand);
}

private void executeFileTransfer(FTPClient ftp) throws IOException, BuildException {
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
    
    log(ACTION_STRS[action] + " " + ACTION_TARGET_STRS[action]);
    transferFiles(ftp);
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