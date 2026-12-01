public void execute() throws BuildException {
    checkAttributes();

    FTPClient ftp = null;
    try {
        ftp = createFTPClient();
        connect(ftp);
        login(ftp);
        configureTransferType(ftp);
        configurePassiveMode(ftp);
        executeInitialCommands(ftp);
        executeAction(ftp);
    } catch (IOException ex) {
        throw new BuildException("error during FTP transfer: " + ex, ex);
    } finally {
        disconnect(ftp);
    }
}

private FTPClient createFTPClient() {
    FTPClient ftp = new FTPClient();
    if (isConfigurationSet) {
        ftp = FTPConfigurator.configure(ftp, this);
    }
    ftp.setRemoteVerificationEnabled(enableRemoteVerification);
    return ftp;
}

private void connect(FTPClient ftp) throws IOException {
    log("Opening FTP connection to " + server, Project.MSG_VERBOSE);

    ftp.connect(server, port);
    if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
        throw new BuildException("FTP connection failed: "
                                 + ftp.getReplyString());
    }

    log("connected", Project.MSG_VERBOSE);
}

private void login(FTPClient ftp) throws IOException {
    log("logging in to FTP server", Project.MSG_VERBOSE);

    boolean loginSucceeded;
    if (account == null) {
        loginSucceeded = ftp.login(userid, password);
    } else {
        loginSucceeded = ftp.login(userid, password, account);
    }

    if (!loginSucceeded) {
        throw new BuildException("Could not login to FTP server");
    }

    log("login succeeded", Project.MSG_VERBOSE);
}

private void configureTransferType(FTPClient ftp) throws IOException {
    int transferType = binary
        ? org.apache.commons.net.ftp.FTP.BINARY_FILE_TYPE
        : org.apache.commons.net.ftp.FTP.ASCII_FILE_TYPE;

    ftp.setFileType(transferType);
    if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
        throw new BuildException("could not set transfer type: "
                                 + ftp.getReplyString());
    }
}

private void configurePassiveMode(FTPClient ftp) {
    if (!passive) {
        return;
    }

    log("entering passive mode", Project.MSG_VERBOSE);
    ftp.enterLocalPassiveMode();

    if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
        throw new BuildException("could not enter into passive mode: "
                                 + ftp.getReplyString());
    }
}

private void executeInitialCommands(FTPClient ftp) throws IOException {
    if (initialSiteCommand != null) {
        executeSiteCommandWithRetry(
            ftp,
            initialSiteCommand,
            "initial site command: " + initialSiteCommand);
    }

    if (umask != null) {
        String command = "umask " + umask;
        executeSiteCommandWithRetry(ftp, command, command);
    }
}

private void executeSiteCommandWithRetry(final FTPClient ftp,
                                         final String command,
                                         String description)
    throws IOException {
    RetryHandler handler = new RetryHandler(retriesAllowed, this);
    executeRetryable(handler, new Retryable() {
        public void execute() throws IOException {
            doSiteCommand(ftp, command);
        }
    }, description);
}

private void executeAction(FTPClient ftp) throws IOException {
    if (action == MK_DIR) {
        makeRemoteDirectoryWithRetry(ftp);
        return;
    }

    if (action == SITE_CMD) {
        executeSiteCommandWithRetry(
            ftp,
            siteCommand,
            "Site Command: " + siteCommand);
        return;
    }

    prepareForTransfer(ftp);
    transferFiles(ftp);
}

private void makeRemoteDirectoryWithRetry(final FTPClient ftp)
    throws IOException {
    RetryHandler handler = new RetryHandler(retriesAllowed, this);
    executeRetryable(handler, new Retryable() {
        public void execute() throws IOException {
            makeRemoteDir(ftp, remotedir);
        }
    }, remotedir);
}

private void prepareForTransfer(FTPClient ftp) throws IOException {
    changeRemoteDirectory(ftp);

    if (newerOnly && timeDiffAuto) {
        timeDiffMillis = getTimeDiff(ftp);
    }

    log(ACTION_STRS[action] + " " + ACTION_TARGET_STRS[action]);
}

private void changeRemoteDirectory(FTPClient ftp) throws IOException {
    if (remotedir == null) {
        return;
    }

    log("changing the remote directory to " + remotedir,
        Project.MSG_VERBOSE);

    ftp.changeWorkingDirectory(remotedir);
    if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
        throw new BuildException("could not change remote directory: "
                                 + ftp.getReplyString());
    }
}

private void disconnect(FTPClient ftp) {
    if (ftp == null || !ftp.isConnected()) {
        return;
    }

    try {
        log("disconnecting", Project.MSG_VERBOSE);
        ftp.logout();
        ftp.disconnect();
    } catch (IOException ex) {
        // Ignore errors while closing the FTP connection.
    }
}