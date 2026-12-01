private void checkIncludePatterns() {
    Map<String, String> newRoots = createNewRootsMap();
    String remoteDir = getRemoteDirectory();
    AntFTPFile baseFTPFile = new AntFTPRootFile(ftp, remoteDir);
    rootPath = baseFTPFile.getAbsolutePath();

    if (newRoots.containsKey("")) {
        scandir(rootPath, "", true);
    } else {
        scanDirectories(newRoots, baseFTPFile);
    }
}

private Map<String, String> createNewRootsMap() {
    Map<String, String> newRoots = new HashMap<>();
    for (String include : includes) {
        String newPattern = SelectorUtils.rtrimWildcardTokens(include);
        newRoots.put(newPattern, include);
    }
    return newRoots;
}

private String getRemoteDirectory() {
    try {
        return ftp.printWorkingDirectory();
    } catch (IOException e) {
        throw new BuildException("could not read current ftp directory", getLocation());
    }
}

private void scanDirectories(Map<String, String> newRoots, AntFTPFile baseFTPFile) {
    for (Map.Entry<String, String> entry : newRoots.entrySet()) {
        String currentElement = entry.getKey();
        String originalPattern = entry.getValue();
        AntFTPFile myFile = new AntFTPFile(baseFTPFile, currentElement);

        if (myFile.exists()) {
            String path = getPath(myFile);
            currentElement = path.replace(remoteFileSep.charAt(0), File.separatorChar);
            if (myFile.isTraverseSymlinks() && !isFollowSymlinks()) {
                continue;
            }
            processFileOrDirectory(myFile, currentElement, originalPattern);
        }
    }
}

private String getPath(AntFTPFile myFile) {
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

private void processFileOrDirectory(AntFTPFile myFile, String currentElement, String originalPattern) {
    if (myFile.isDirectory()) {
        processDirectory(myFile, currentElement);
    } else {
        processFile(currentElement, originalPattern);
    }
}

private void processDirectory(AntFTPFile myFile, String currentElement) {
    if (isIncluded(currentElement) && currentElement.length() > 0) {
        accountForIncludedDir(currentElement, myFile, true);
    } else {
        if (currentElement.length() > 0 && currentElement.charAt(currentElement.length() - 1) != File.separatorChar) {
            currentElement = currentElement + File.separatorChar;
        }
        scandir(myFile.getAbsolutePath(), currentElement, true);
    }
}

private void processFile(String currentElement, String originalPattern) {
    if ((isCaseSensitive && originalPattern.equals(currentElement)) || (!isCaseSensitive && originalPattern.equalsIgnoreCase(currentElement))) {
        accountForIncludedFile(currentElement);
    }
}