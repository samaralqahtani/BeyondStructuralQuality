public void execute() throws BuildException {
    checkAttributes();

    FTPClient ftp = null;

    try {
        ftp = initializeFTPConnection();

        configureFTPConnection(ftp);

        if (initialSiteCommand != null) {
            executeRetryableCommand(ftp, initialSiteCommand, "initial site command: " + initialSiteCommand);
        }

        if (umask != null) {
            executeRetryableCommand(ftp, "umask " + umask, "umask " + umask);
        }

        performAction(ftp);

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

    if (!loginToFTP(ftp)) {
        throw new BuildException("Could not login to FTP server");
    }

    log("Login succeeded", Project.MSG_VERBOSE);
    return ftp;
}

private boolean loginToFTP(FTPClient ftp) throws IOException {
    if (account != null) {
        return ftp.login(userid, password, account);
    }
    return ftp.login(userid, password);
}

private void configureFTPConnection(FTPClient ftp) throws IOException, BuildException {
    setTransferType(ftp);
    if (passive) {
        enterPassiveMode(ftp);
    }
}

private void setTransferType(FTPClient ftp) throws IOException, BuildException {
    int fileType = binary ? org.apache.commons.net.ftp.FTP.BINARY_FILE_TYPE : org.apache.commons.net.ftp.FTP.ASCII_FILE_TYPE;
    ftp.setFileType(fileType);

    if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
        throw new BuildException("Could not set transfer type: " + ftp.getReplyString());
    }
}

private void enterPassiveMode(FTPClient ftp) throws IOException, BuildException {
    log("Entering passive mode", Project.MSG_VERBOSE);
    ftp.enterLocalPassiveMode();

    if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
        throw new BuildException("Could not enter into passive mode: " + ftp.getReplyString());
    }
}

private void executeRetryableCommand(FTPClient ftp, String command, String logMessage) throws IOException {
    RetryHandler handler = new RetryHandler(retriesAllowed, this);
    executeRetryable(handler, () -> doSiteCommand(ftp, command), logMessage);
}

private void performAction(FTPClient ftp) throws IOException, BuildException {
    if (action == MK_DIR) {
        executeRetryableCommand(ftp, remotedir, remotedir);
    } else if (action == SITE_CMD) {
        executeRetryableCommand(ftp, siteCommand, "Site Command: " + siteCommand);
    } else {
        handleFileTransferActions(ftp);
    }
}

private void handleFileTransferActions(FTPClient ftp) throws IOException, BuildException {
    if (remotedir != null) {
        changeRemoteDirectory(ftp);
    }

    if (newerOnly && timeDiffAuto) {
        timeDiffMillis = getTimeDiff(ftp);
    }

    log(ACTION_STRS[action] + " " + ACTION_TARGET_STRS[action]);
    transferFiles(ftp);
}

private void changeRemoteDirectory(FTPClient ftp) throws IOException, BuildException {
    log("Changing the remote directory to " + remotedir, Project.MSG_VERBOSE);
    ftp.changeWorkingDirectory(remotedir);

    if (!FTPReply.isPositiveCompletion(ftp.getReplyCode())) {
        throw new BuildException("Could not change remote directory: " + ftp.getReplyString());
    }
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