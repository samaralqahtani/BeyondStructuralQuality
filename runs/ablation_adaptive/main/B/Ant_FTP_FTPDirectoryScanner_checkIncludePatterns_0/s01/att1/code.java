private void checkIncludePatterns() {
    Map<String, String> newRoots = prepareNewRoots();
    String remoteDir = getRemoteDir();
    AntFTPFile baseFTPFile = new AntFTPRootFile(ftp, remoteDir);
    rootPath = baseFTPFile.getAbsolutePath();

    if (newRoots.containsKey("")) {
        scandir(rootPath, "", true);
    } else {
        scanSpecifiedRoots(newRoots, baseFTPFile);
    }
}

private Map<String, String> prepareNewRoots() {
    Map<String, String> newRoots = new HashMap<>();
    for (String include : includes) {
        String newPattern = SelectorUtils.rtrimWildcardTokens(include);
        newRoots.put(newPattern, include);
    }
    return newRoots;
}

private String getRemoteDir() {
    if (remotedir == null) {
        try {
            remotedir = ftp.printWorkingDirectory();
        } catch (IOException e) {
            throw new BuildException("could not read current ftp directory", getLocation());
        }
    }
    return remotedir;
}

private void scanSpecifiedRoots(Map<String, String> newRoots, AntFTPFile baseFTPFile) {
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

            if (myFile.isDirectory()) {
                handleDirectory(currentElement, myFile);
            } else {
                handleFile(currentElement, originalPattern);
            }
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

private void handleDirectory(String currentElement, AntFTPFile myFile) {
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
    if ((isCaseSensitive && originalPattern.equals(currentElement)) || (!isCaseSensitive && originalPattern.equalsIgnoreCase(currentElement))) {
        accountForIncludedFile(currentElement);
    }
}