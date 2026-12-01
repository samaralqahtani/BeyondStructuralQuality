private void checkIncludePatterns() {
    Hashtable newRoots = prepareIncludePatterns();
    if (remotedir == null) {
        remotedir = getRemoteDirectory();
    }

    AntFTPFile baseFTPFile = new AntFTPRootFile(ftp, remotedir);
    rootPath = baseFTPFile.getAbsolutePath();

    if (newRoots.containsKey("")) {
        scandir(rootPath, "", true);
    } else {
        processIncludePatterns(newRoots, baseFTPFile);
    }
}

private Hashtable prepareIncludePatterns() {
    Hashtable newRoots = new Hashtable();
    for (int i = 0; i < includes.length; i++) {
        String newPattern = SelectorUtils.rtrimWildcardTokens(includes[i]);
        newRoots.put(newPattern, includes[i]);
    }
    return newRoots;
}

private String getRemoteDirectory() {
    try {
        return ftp.printWorkingDirectory();
    } catch (IOException e) {
        throw new BuildException("Could not read current FTP directory", getLocation());
    }
}

private void processIncludePatterns(Hashtable newRoots, AntFTPFile baseFTPFile) {
    Enumeration keys = newRoots.keys();
    while (keys.hasMoreElements()) {
        String currentElement = (String) keys.nextElement();
        String originalPattern = (String) newRoots.get(currentElement);
        AntFTPFile myFile = new AntFTPFile(baseFTPFile, currentElement);

        if (processFile(myFile, currentElement, originalPattern)) {
            continue;
        }
    }
}

private boolean processFile(AntFTPFile myFile, String currentElement, String originalPattern) {
    boolean isOK = true;
    boolean traversesSymlinks = false;
    String path = null;

    if (myFile.exists()) {
        path = handleExistingFile(myFile);
        traversesSymlinks = myFile.isTraverseSymlinks();
    } else {
        isOK = false;
    }

    if (isOK) {
        currentElement = path.replace(remoteFileSep.charAt(0), File.separatorChar);
        if (!isFollowSymlinks() && traversesSymlinks) {
            return true;
        }

        handleFileOrDirectory(myFile, currentElement, originalPattern);
    }
    return false;
}

private String handleExistingFile(AntFTPFile myFile) {
    forceRemoteSensitivityCheck();
    if (remoteSensitivityChecked && remoteSystemCaseSensitive && isFollowSymlinks()) {
        return myFile.getFastRelativePath();
    } else {
        try {
            return myFile.getRelativePath();
        } catch (IOException | BuildException e) {
            throw new BuildException(e, getLocation());
        }
    }
}

private void handleFileOrDirectory(AntFTPFile myFile, String currentElement, String originalPattern) {
    if (myFile.isDirectory()) {
        handleDirectory(myFile, currentElement);
    } else {
        handleFile(currentElement, originalPattern);
    }
}

private void handleDirectory(AntFTPFile myFile, String currentElement) {
    if (isIncluded(currentElement) && currentElement.length() > 0) {
        accountForIncludedDir(currentElement, myFile, true);
    } else {
        if (currentElement.length() > 0 && currentElement.charAt(currentElement.length() - 1) != File.separatorChar) {
            currentElement += File.separatorChar;
        }
        scandir(myFile.getAbsolutePath(), currentElement, true);
    }
}

private void handleFile(String currentElement, String originalPattern) {
    if (isCaseSensitive && originalPattern.equals(currentElement)) {
        accountForIncludedFile(currentElement);
    } else if (!isCaseSensitive && originalPattern.equalsIgnoreCase(currentElement)) {
        accountForIncludedFile(currentElement);
    }
}