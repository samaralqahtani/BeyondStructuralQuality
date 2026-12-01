private void checkIncludePatterns() {
    Map<String, String> newRoots = initializeNewRoots();
    initializeRemoteDir();
    AntFTPFile baseFTPFile = new AntFTPRootFile(ftp, remotedir);
    rootPath = baseFTPFile.getAbsolutePath();

    if (newRoots.containsKey("")) {
        scandir(rootPath, "", true);
    } else {
        scanDirectories(newRoots, baseFTPFile);
    }
}

private Map<String, String> initializeNewRoots() {
    Map<String, String> newRoots = new HashMap<>();
    for (String include : includes) {
        String newPattern = SelectorUtils.rtrimWildcardTokens(include);
        newRoots.put(newPattern, include);
    }
    return newRoots;
}

private void initializeRemoteDir() {
    if (remotedir == null) {
        try {
            remotedir = ftp.printWorkingDirectory();
        } catch (IOException e) {
            throw new BuildException("could not read current ftp directory", getLocation());
        }
    }
}

private void scanDirectories(Map<String, String> newRoots, AntFTPFile baseFTPFile) {
    for (Map.Entry<String, String> entry : newRoots.entrySet()) {
        String currentElement = entry.getKey();
        String originalPattern = entry.getValue();
        AntFTPFile myFile = new AntFTPFile(baseFTPFile, currentElement);
        String path = processFile(myFile);

        if (path != null) {
            currentElement = path.replace(remoteFileSep.charAt(0), File.separatorChar);
            processDirectory(myFile, currentElement, originalPattern);
        }
    }
}

private String processFile(AntFTPFile myFile) {
    if (myFile.exists()) {
        forceRemoteSensitivityCheck();
        if (remoteSensitivityChecked && remoteSystemCaseSensitive && isFollowSymlinks()) {
            return myFile.getFastRelativePath();
        } else {
            return getRelativePath(myFile);
        }
    }
    return null;
}

private String getRelativePath(AntFTPFile myFile) {
    try {
        return myFile.getRelativePath();
    } catch (IOException | BuildException e) {
        throw new BuildException(e, getLocation());
    }
}

private void processDirectory(AntFTPFile myFile, String currentElement, String originalPattern) {
    if (!isFollowSymlinks() && myFile.isTraverseSymlinks()) {
        return;
    }

    if (myFile.isDirectory()) {
        processIncludedDirectory(myFile, currentElement);
    } else {
        processIncludedFile(currentElement, originalPattern);
    }
}

private void processIncludedDirectory(AntFTPFile myFile, String currentElement) {
    if (isIncluded(currentElement) && currentElement.length() > 0) {
        accountForIncludedDir(currentElement, myFile, true);
    } else {
        if (currentElement.length() > 0 && currentElement.charAt(currentElement.length() - 1) != File.separatorChar) {
            currentElement += File.separatorChar;
        }
        scandir(myFile.getAbsolutePath(), currentElement, true);
    }
}

private void processIncludedFile(String currentElement, String originalPattern) {
    if ((isCaseSensitive && originalPattern.equals(currentElement)) || (!isCaseSensitive && originalPattern.equalsIgnoreCase(currentElement))) {
        accountForIncludedFile(currentElement);
    }
}