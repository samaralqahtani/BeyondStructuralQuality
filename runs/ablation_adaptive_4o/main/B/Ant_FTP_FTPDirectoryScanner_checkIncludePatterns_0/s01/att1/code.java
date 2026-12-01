private void checkIncludePatterns() {
    Hashtable newRoots = extractNewRoots();
    initializeRemoteDirectory();

    AntFTPFile baseFTPFile = new AntFTPRootFile(ftp, remotedir);
    rootPath = baseFTPFile.getAbsolutePath();

    if (newRoots.containsKey("")) {
        // Scan everything
        scandir(rootPath, "", true);
    } else {
        scanMatchingDirectories(newRoots, baseFTPFile);
    }
}

private Hashtable extractNewRoots() {
    Hashtable newRoots = new Hashtable();
    for (int i = 0; i < includes.length; i++) {
        String newPattern = SelectorUtils.rtrimWildcardTokens(includes[i]);
        newRoots.put(newPattern, includes[i]);
    }
    return newRoots;
}

private void initializeRemoteDirectory() {
    if (remotedir == null) {
        try {
            remotedir = ftp.printWorkingDirectory();
        } catch (IOException e) {
            throw new BuildException("Could not read current FTP directory", getLocation());
        }
    }
}

private void scanMatchingDirectories(Hashtable newRoots, AntFTPFile baseFTPFile) {
    Enumeration keys = newRoots.keys();

    while (keys.hasMoreElements()) {
        String currentElement = (String) keys.nextElement();
        String originalPattern = (String) newRoots.get(currentElement);
        AntFTPFile currentFile = new AntFTPFile(baseFTPFile, currentElement);

        if (processFile(currentFile, originalPattern)) {
            String relativePath = getRelativePath(currentFile);
            if (relativePath != null) {
                handleFileOrDirectory(currentFile, relativePath, originalPattern);
            }
        }
    }
}

private boolean processFile(AntFTPFile file, String originalPattern) {
    if (!file.exists()) {
        return false;
    }

    forceRemoteSensitivityCheck();
    if (remoteSensitivityChecked && remoteSystemCaseSensitive && isFollowSymlinks()) {
        return true;
    }

    try {
        file.getRelativePath();
        return true;
    } catch (IOException | BuildException e) {
        return false;
    }
}

private String getRelativePath(AntFTPFile file) {
    try {
        return file.getRelativePath().replace(remoteFileSep.charAt(0), File.separatorChar);
    } catch (IOException e) {
        throw new BuildException(e, getLocation());
    }
}

private void handleFileOrDirectory(AntFTPFile file, String relativePath, String originalPattern) {
    if (!isFollowSymlinks() && file.isTraverseSymlinks()) {
        return;
    }

    if (file.isDirectory()) {
        handleDirectory(file, relativePath);
    } else {
        handleFile(relativePath, originalPattern);
    }
}

private void handleDirectory(AntFTPFile file, String relativePath) {
    if (isIncluded(relativePath) && relativePath.length() > 0) {
        accountForIncludedDir(relativePath, file, true);
    } else {
        if (relativePath.length() > 0 && relativePath.charAt(relativePath.length() - 1) != File.separatorChar) {
            relativePath += File.separatorChar;
        }
        scandir(file.getAbsolutePath(), relativePath, true);
    }
}

private void handleFile(String relativePath, String originalPattern) {
    if (isCaseSensitive && originalPattern.equals(relativePath)) {
        accountForIncludedFile(relativePath);
    } else if (!isCaseSensitive && originalPattern.equalsIgnoreCase(relativePath)) {
        accountForIncludedFile(relativePath);
    }
}