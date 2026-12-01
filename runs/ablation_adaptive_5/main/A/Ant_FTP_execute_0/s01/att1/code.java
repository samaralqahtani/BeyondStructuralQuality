public void execute() throws BuildException {
    checkAttributes();

    FTPClient ftp = null;
    try {
        ftp = createClient();
        connectAndLogin(ftp);
        configureTransfer(ftp);
        executeInitialCommands(ftp);
        executeAction(ftp);
    } catch (IOException ex) {
        throw new BuildException("error during FTP transfer: " + ex, ex);
    } finally {
        disconnect(ftp);
    }
}

private FTPClient createClient() {
    FTPClient ftp = new FTPClient();
    if (isConfigurationSet) {
        ftp = FTPConfigurator.configure(ftp, this);
    }
    ftp.setRemoteVerificationEnabled(enableRemoteVerification);
    return ftp;
}

private void connectAndLogin(FTPClient ftp) throws IOException {
    log("Opening FTP connection to " + server, Project.MSG_VERBOSE);

    ftp.connect(server, port);
    ensurePositiveReply(ftp, "FTP connection failed: ");

    log("connected", Project.MSG_VERBOSE);
    log("logging in to FTP server", Project.MSG_VERBOSE);

    boolean loggedIn = account == null
        ? ftp.login(userid, password)
        : ftp.login(userid, password, account);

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

private void executeInitialCommands(final FTPClient ftp) throws IOException {
    if (initialSiteCommand != null) {
        executeSiteCommandWithRetry(
            ftp,
            initialSiteCommand,
            "initial site command: " + initialSiteCommand
        );
    }

    if (umask != null) {
        String command = "umask " + umask;
        executeSiteCommandWithRetry(ftp, command, command);
    }
}

private void executeAction(final FTPClient ftp) throws IOException {
    if (action == MK_DIR) {
        executeWithRetry(new Retryable() {
            public void execute() throws IOException {
                makeRemoteDir(ftp, remotedir);
            }
        }, remotedir);
        return;
    }

    if (action == SITE_CMD) {
        executeSiteCommandWithRetry(
            ftp,
            siteCommand,
            "Site Command: " + siteCommand
        );
        return;
    }

    prepareTransfer(ftp);
    log(ACTION_STRS[action] + " " + ACTION_TARGET_STRS[action]);
    transferFiles(ftp);
}

private void prepareTransfer(FTPClient ftp) throws IOException {
    if (remotedir != null) {
        changeRemoteDirectory(ftp);
    }

    if (newerOnly && timeDiffAuto) {
        timeDiffMillis = getTimeDiff(ftp);
    }
}

private void changeRemoteDirectory(FTPClient ftp) throws IOException {
    log(
        "changing the remote directory to " + remotedir,
        Project.MSG_VERBOSE
    );

    ftp.changeWorkingDirectory(remotedir);
    ensurePositiveReply(ftp, "could not change remote directory: ");
}

private void executeSiteCommandWithRetry(
    final FTPClient ftp,
    final String command,
    String description
) throws IOException {
    executeWithRetry(new Retryable() {
        public void execute() throws IOException {
            doSiteCommand(ftp, command);
        }
    }, description);
}

private void executeWithRetry(
    Retryable operation,
    String description
) throws IOException {
    RetryHandler retryHandler = new RetryHandler(retriesAllowed, this);
    executeRetryable(retryHandler, operation, description);
}

private void ensurePositiveReply(FTPClient ftp, String message) {
    if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
        throw new BuildException(message + ftp.getReplyString());
    }
}

private void disconnect(FTPClient ftp) {
    if (ftp == null || !ftp.isConnected()) {
        return;
    }

    log("disconnecting", Project.MSG_VERBOSE);

    try {
        ftp.logout();
    } catch (IOException ex) {
        // Ignore logout failures and still attempt to disconnect.
    }

    try {
        ftp.disconnect();
    } catch (IOException ex) {
        // Ignore disconnect failures.
    }
}