public void execute() throws BuildException {
    checkAttributes();

    FTPClient ftp = null;

    try {
        ftp = connectAndLogin();
        
        configureFTPClient(ftp);
        
        executeInitialCommands(ftp);
        
        performAction(ftp);

    } catch (IOException ex) {
        throw new BuildException("error during FTP transfer: " + ex, ex);
    } finally {
        disconnectFTPClient(ftp);
    }
}

private FTPClient connectAndLogin() throws BuildException, IOException {
    log("Opening FTP connection to " + server, Project.MSG_VERBOSE);

    FTPClient ftp = new FTPClient();
    if (this.isConfigurationSet) {
        ftp = FTPConfigurator.configure(ftp, this);
    }

    ftp.setRemoteVerificationEnabled(enableRemoteVerification);
    ftp.connect(server, port);
    if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
        throw new BuildException("FTP connection failed: "
                                 + ftp.getReplyString());
    }

    log("connected", Project.MSG_VERBOSE);
    log("logging in to FTP server", Project.MSG_VERBOSE);

    if ((this.account != null && !ftp.login(userid, password, account))
        || (this.account == null && !ftp.login(userid, password))) {
        throw new BuildException("Could not login to FTP server");
    }

    log("login succeeded", Project.MSG_VERBOSE);
    return ftp;
}

private void configureFTPClient(FTPClient ftp) throws BuildException, IOException {
    setTransferType(ftp);
    setPassiveMode(ftp);
}

private void setTransferType(FTPClient ftp) throws BuildException, IOException {
    if (binary) {
        ftp.setFileType(org.apache.commons.net.ftp.FTP.BINARY_FILE_TYPE);
    } else {
        ftp.setFileType(org.apache.commons.net.ftp.FTP.ASCII_FILE_TYPE);
    }
    
    if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
        throw new BuildException("could not set transfer type: "
                                 + ftp.getReplyString());
    }
}

private void setPassiveMode(FTPClient ftp) throws BuildException, IOException {
    if (passive) {
        log("entering passive mode", Project.MSG_VERBOSE);
        ftp.enterLocalPassiveMode();
        if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
            throw new BuildException("could not enter into passive "
                                     + "mode: " + ftp.getReplyString());
        }
    }
}

private void executeInitialCommands(FTPClient ftp) throws IOException {
    executeInitialSiteCommand(ftp);
    executeUmaskCommand(ftp);
}

private void executeInitialSiteCommand(FTPClient ftp) {
    if (this.initialSiteCommand != null) {
        RetryHandler h = new RetryHandler(this.retriesAllowed, this);
        final FTPClient lftp = ftp;
        executeRetryable(h, new Retryable() {
                public void execute() throws IOException {
                    doSiteCommand(lftp, FTP.this.initialSiteCommand);
                }
            }, "initial site command: " + this.initialSiteCommand);
    }
}

private void executeUmaskCommand(FTPClient ftp) {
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

private void performAction(FTPClient ftp) throws IOException, BuildException {
    switch (action) {
        case MK_DIR:
            executeMakeDirectory(ftp);
            break;
        case SITE_CMD:
            executeSiteCommand(ftp);
            break;
        default:
            executeDefaultAction(ftp);
            break;
    }
}

private void executeMakeDirectory(FTPClient ftp) {
    RetryHandler h = new RetryHandler(this.retriesAllowed, this);
    final FTPClient lftp = ftp;
    executeRetryable(h, new Retryable() {
            public void execute() throws IOException {
                makeRemoteDir(lftp, remotedir);
            }
        }, remotedir);
}

private void executeSiteCommand(FTPClient ftp) {
    RetryHandler h = new RetryHandler(this.retriesAllowed, this);
    final FTPClient lftp = ftp;
    executeRetryable(h, new Retryable() {
            public void execute() throws IOException {
                doSiteCommand(lftp, FTP.this.siteCommand);
            }
        }, "Site Command: " + this.siteCommand);
}

private void executeDefaultAction(FTPClient ftp) throws IOException, BuildException {
    if (remotedir != null) {
        log("changing the remote directory to " + remotedir,
            Project.MSG_VERBOSE);
        ftp.changeWorkingDirectory(remotedir);
        if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
            throw new BuildException("could not change remote "
                                     + "directory: " + ftp.getReplyString());
        }
    }
    
    if (newerOnly && timeDiffAuto) {
        // in this case we want to find how much time span there is between local
        // and remote
        timeDiffMillis = getTimeDiff(ftp);
    }
    
    log(ACTION_STRS[action] + " " + ACTION_TARGET_STRS[action]);
    transferFiles(ftp);
}

private void disconnectFTPClient(FTPClient ftp) {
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