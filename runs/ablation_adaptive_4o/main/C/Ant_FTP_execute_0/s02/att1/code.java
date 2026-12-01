public void execute() throws BuildException {
    checkAttributes();

    FTPClient ftp = null;

    try {
        ftp = initializeFTPConnection();

        if (binary) {
            setFTPFileType(ftp, org.apache.commons.net.ftp.FTP.BINARY_FILE_TYPE, "binary");
        } else {
            setFTPFileType(ftp, org.apache.commons.net.ftp.FTP.ASCII_FILE_TYPE, "ASCII");
        }

        if (passive) {
            enterPassiveMode(ftp);
        }

        executeInitialCommands(ftp);

        if (action == MK_DIR) {
            executeRetryableCommand(ftp, () -> makeRemoteDir(ftp, remotedir), remotedir);
        } else if (action == SITE_CMD) {
            executeRetryableCommand(ftp, () -> doSiteCommand(ftp, siteCommand), "Site Command: " + siteCommand);
        } else {
            handleFileTransfer(ftp);
        }

    } catch (IOException ex) {
        throw new BuildException("Error during FTP transfer: " + ex, ex);
    } finally {
        disconnectFTP(ftp);
    }
}

private FTPClient initializeFTPConnection() throws IOException, BuildException {
    log("Opening FTP connection to " + server, Project.MSG_VERBOSE);

    FTPClient ftp = new FTPClient();
    if (isConfigurationSet) {
        ftp = FTPConfigurator.configure(ftp, this);
    }

    ftp.setRemoteVerificationEnabled(enableRemoteVerification);
    ftp.connect(server, port);

    if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
        throw new BuildException("FTP connection failed: " + ftp.getReplyString());
    }

    log("Connected", Project.MSG_VERBOSE);
    log("Logging in to FTP server", Project.MSG_VERBOSE);

    boolean loginSuccessful = (account != null)
            ? ftp.login(userid, password, account)
            : ftp.login(userid, password);

    if (!loginSuccessful) {
        throw new BuildException("Could not login to FTP server");
    }

    log("Login succeeded", Project.MSG_VERBOSE);
    return ftp;
}

private void setFTPFileType(FTPClient ftp, int fileType, String typeName) throws IOException, BuildException {
    ftp.setFileType(fileType);
    if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
        throw new BuildException("Could not set transfer type to " + typeName + ": " + ftp.getReplyString());
    }
}

private void enterPassiveMode(FTPClient ftp) throws IOException, BuildException {
    log("Entering passive mode", Project.MSG_VERBOSE);
    ftp.enterLocalPassiveMode();
    if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
        throw new BuildException("Could not enter into passive mode: " + ftp.getReplyString());
    }
}

private void executeInitialCommands(FTPClient ftp) throws IOException, BuildException {
    if (initialSiteCommand != null) {
        executeRetryableCommand(ftp, () -> doSiteCommand(ftp, initialSiteCommand), "Initial site command: " + initialSiteCommand);
    }

    if (umask != null) {
        executeRetryableCommand(ftp, () -> doSiteCommand(ftp, "umask " + umask), "umask " + umask);
    }
}

private void handleFileTransfer(FTPClient ftp) throws IOException, BuildException {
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

private void executeRetryableCommand(FTPClient ftp, Retryable command, String description) throws IOException, BuildException {
    RetryHandler retryHandler = new RetryHandler(retriesAllowed, this);
    executeRetryable(retryHandler, command, description);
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