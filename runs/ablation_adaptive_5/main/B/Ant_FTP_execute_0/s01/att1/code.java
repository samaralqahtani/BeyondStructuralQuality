private FTPClient createClient() {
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
    ensurePositiveReply(ftp, "FTP connection failed: ");

    log("connected", Project.MSG_VERBOSE);
}

private void login(FTPClient ftp) throws IOException {
    log("logging in to FTP server", Project.MSG_VERBOSE);

    boolean loggedIn;
    if (account == null) {
        loggedIn = ftp.login(userid, password);
    } else {
        loggedIn = ftp.login(userid, password, account);
    }

    if (!loggedIn) {
        throw new BuildException("Could not login to FTP server");
    }

    log("login succeeded", Project.MSG_VERBOSE);
}

private void configureTransfer(FTPClient ftp) throws IOException {
    int fileType = binary
        ? org.apache.commons.net.ftp.FTP.BINARY_FILE_TYPE
        : org.apache.commons.net.ftp.FTP.ASCII_FILE_TYPE;

    ftp.setFileType(fileType);
    ensurePositiveReply(ftp, "could not set transfer type: ");

    if (passive) {
        enterPassiveMode(ftp);
    }
}

private void enterPassiveMode(FTPClient ftp) {
    log("entering passive mode", Project.MSG_VERBOSE);
    ftp.enterLocalPassiveMode();
    ensurePositiveReply(ftp, "could not enter into passive mode: ");
}

private void ensurePositiveReply(FTPClient ftp, String message) {
    if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
        throw new BuildException(message + ftp.getReplyString());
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

private void executeMakeDirectoryWithRetry(final FTPClient ftp)
    throws IOException {
    RetryHandler handler = new RetryHandler(retriesAllowed, this);
    executeRetryable(handler, new Retryable() {
        public void execute() throws IOException {
            makeRemoteDir(ftp, remotedir);
        }
    }, remotedir);
}

private void executeConfiguredAction(FTPClient ftp) throws IOException {
    if (action == MK_DIR) {
        executeMakeDirectoryWithRetry(ftp);
        return;
    }

    if (action == SITE_CMD) {
        executeSiteCommandWithRetry(
            ftp,
            siteCommand,
            "Site Command: " + siteCommand);
        return;
    }

    prepareRemoteDirectory(ftp);
    calculateTimeDifference(ftp);

    log(ACTION_STRS[action] + " " + ACTION_TARGET_STRS[action]);
    transferFiles(ftp);
}

private void prepareRemoteDirectory(FTPClient ftp) throws IOException {
    if (remotedir == null) {
        return;
    }

    log("changing the remote directory to " + remotedir,
        Project.MSG_VERBOSE);
    ftp.changeWorkingDirectory(remotedir);
    ensurePositiveReply(ftp, "could not change remote directory: ");
}

private void calculateTimeDifference(FTPClient ftp) {
    if (newerOnly && timeDiffAuto) {
        timeDiffMillis = getTimeDiff(ftp);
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
        // Ignore errors while closing the connection.
    }
}

public void execute() throws BuildException {
    checkAttributes();

    FTPClient ftp = null;
    try {
        ftp = createClient();
        connect(ftp);
        login(ftp);
        configureTransfer(ftp);
        executeInitialCommands(ftp);
        executeConfiguredAction(ftp);
    } catch (IOException ex) {
        throw new BuildException("error during FTP transfer: " + ex, ex);
    } finally {
        disconnect(ftp);
    }
}