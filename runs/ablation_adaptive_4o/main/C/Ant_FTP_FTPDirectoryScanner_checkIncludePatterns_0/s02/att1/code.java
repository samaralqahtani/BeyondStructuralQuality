private void checkIncludePatterns() {
    Map newRoots = prepareIncludePatterns();
    initializeRemoteDirectory();

    AntFTPFile baseFTPFile = new AntFTPRootFile(ftp, remotedir);
    rootPath = baseFTPFile.getAbsolutePath();

    if (newRoots.containsKey("")) {
        // Scan everything if root pattern is empty
        scandir(rootPath, "", true);
    } else {
        scanMatchingDirectories(newRoots, baseFTPFile);
    }
}

private Map prepareIncludePatterns() {
    Map newRoots = new HashMap();
    for (String include : includes) {
        String newPattern = SelectorUtils.rtrimWildcardTokens(include);
        newRoots.put(newPattern, include);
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

private void scanMatchingDirectories(Map newRoots, AntFTPFile baseFTPFile) {
    for (Iterator it = newRoots.keySet().iterator(); it.hasNext(); ) {
        String currentElement = (String) it.next();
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
        currentElement = normalizePath(path);
        if (!isFollowSymlinks() && traversesSymlinks) {
            return true;
        }

        if (myFile.isDirectory()) {
            processDirectory(myFile, currentElement);
        } else {
            processFileMatch(currentElement, originalPattern);
        }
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

private String normalizePath(String path) {
    return path.replace(remoteFileSep.charAt(0), File.separatorChar);
}

private void processDirectory(AntFTPFile myFile, String currentElement) {
    if (isIncluded(currentElement) && currentElement.length() > 0) {
        accountForIncludedDir(currentElement, myFile, true);
    } else {
        if (currentElement.length() > 0 && currentElement.charAt(currentElement.length() - 1) != File.separatorChar) {
            currentElement += File.separatorChar;
        }
        scandir(myFile.getAbsolutePath(), currentElement, true);
    }
}

private void processFileMatch(String currentElement, String originalPattern) {
    if (isCaseSensitive && originalPattern.equals(currentElement)) {
        accountForIncludedFile(currentElement);
    } else if (!isCaseSensitive && originalPattern.equalsIgnoreCase(currentElement)) {
        accountForIncludedFile(currentElement);
    }
}