public void execute() throws BuildException {
    checkAttributes();

    FTPClient ftp = null;

    try {
        ftp = establishConnection();
        
        configureConnection(ftp);
        
        performAuthentication(ftp);
        
        setTransferMode(ftp);
        
        handlePassiveMode(ftp);
        
        executeInitialCommands(ftp);
        
        executeAction(ftp);

    } catch (IOException ex) {
        throw new BuildException("error during FTP transfer: " + ex, ex);
    } finally {
        disconnectSafely(ftp);
    }
}

private FTPClient establishConnection() throws BuildException {
    log("Opening FTP connection to " + server, Project.MSG_VERBOSE);
    
    FTPClient ftp = new FTPClient();
    if (this.isConfigurationSet) {
        ftp = FTPConfigurator.configure(ftp, this);
    }
    
    ftp.setRemoteVerificationEnabled(enableRemoteVerification);
    
    try {
        ftp.connect(server, port);
        if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
            throw new BuildException("FTP connection failed: "
                                     + ftp.getReplyString());
        }
        log("connected", Project.MSG_VERBOSE);
    } catch (IOException e) {
        throw new BuildException("Could not connect to FTP server", e);
    }
    
    return ftp;
}

private void performAuthentication(FTPClient ftp) throws BuildException {
    log("logging in to FTP server", Project.MSG_VERBOSE);
    
    boolean loginSuccess;
    try {
        if (this.account != null) {
            loginSuccess = ftp.login(userid, password, account);
        } else {
            loginSuccess = ftp.login(userid, password);
        }
    } catch (IOException e) {
        throw new BuildException("Could not login to FTP server", e);
    }
    
    if (!loginSuccess) {
        throw new BuildException("Could not login to FTP server");
    }
    
    log("login succeeded", Project.MSG_VERBOSE);
}

private void setTransferMode(FTPClient ftp) throws BuildException {
    try {
        if (binary) {
            ftp.setFileType(org.apache.commons.net.ftp.FTP.BINARY_FILE_TYPE);
        } else {
            ftp.setFileType(org.apache.commons.net.ftp.FTP.ASCII_FILE_TYPE);
        }
        
        if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
            throw new BuildException("could not set transfer type: "
                                     + ftp.getReplyString());
        }
    } catch (IOException e) {
        throw new BuildException("could not set transfer type", e);
    }
}

private void handlePassiveMode(FTPClient ftp) throws BuildException {
    if (passive) {
        log("entering passive mode", Project.MSG_VERBOSE);
        try {
            ftp.enterLocalPassiveMode();
            if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
                throw new BuildException("could not enter into passive "
                                         + "mode: " + ftp.getReplyString());
            }
        } catch (IOException e) {
            throw new BuildException("could not enter passive mode", e);
        }
    }
}

private void executeInitialCommands(FTPClient ftp) throws IOException {
    // If an initial command was configured then send it.
    if (this.initialSiteCommand != null) {
        RetryHandler h = new RetryHandler(this.retriesAllowed, this);
        final FTPClient lftp = ftp;
        executeRetryable(h, new Retryable() {
                public void execute() throws IOException {
                    doSiteCommand(lftp, FTP.this.initialSiteCommand);
                }
            }, "initial site command: " + this.initialSiteCommand);
    }

    // For a unix ftp server you can set the default mask for all files
    // created.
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
        RetryHandler h = new RetryHandler(this.retriesAllowed, this);
        final FTPClient lftp = ftp;
        executeRetryable(h, new Retryable() {
                public void execute() throws IOException {
                    makeRemoteDir(lftp, remotedir);
                }
            }, remotedir);
    } else if (action == SITE_CMD) {
        RetryHandler h = new RetryHandler(this.retriesAllowed, this);
        final FTPClient lftp = ftp;
        executeRetryable(h, new Retryable() {
                public void execute() throws IOException {
                    doSiteCommand(lftp, FTP.this.siteCommand);
                }
            }, "Site Command: " + this.siteCommand);
    } else {
        changeToRemoteDirectory(ftp);
        handleTimeDifference(ftp);
        log(ACTION_STRS[action] + " " + ACTION_TARGET_STRS[action]);
        transferFiles(ftp);
    }
}

private void changeToRemoteDirectory(FTPClient ftp) throws BuildException {
    if (remotedir != null) {
        log("changing the remote directory to " + remotedir,
            Project.MSG_VERBOSE);
        try {
            ftp.changeWorkingDirectory(remotedir);
            if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
                throw new BuildException("could not change remote "
                                         + "directory: " + ftp.getReplyString());
            }
        } catch (IOException e) {
            throw new BuildException("could not change remote directory", e);
        }
    }
}

private void handleTimeDifference(FTPClient ftp) throws IOException {
    if (newerOnly && timeDiffAuto) {
        // in this case we want to find how much time span there is between local
        // and remote
        timeDiffMillis = getTimeDiff(ftp);
    }
}

private void disconnectSafely(FTPClient ftp) {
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

private void configureConnection(FTPClient ftp) throws BuildException {
    // Configuration is handled during connection establishment
}