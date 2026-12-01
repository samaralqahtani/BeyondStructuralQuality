private void checkIncludePatterns() {
    Hashtable<String, String> newRoots = extractNewRoots();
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

private Hashtable<String, String> extractNewRoots() {
    Hashtable<String, String> newRoots = new Hashtable<>();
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

private void scanMatchingDirectories(Hashtable<String, String> newRoots, AntFTPFile baseFTPFile) {
    Enumeration<String> keys = newRoots.keys();

    while (keys.hasMoreElements()) {
        String currentElement = keys.nextElement();
        String originalPattern = newRoots.get(currentElement);
        AntFTPFile currentFile = new AntFTPFile(baseFTPFile, currentElement);

        if (processFile(currentFile, currentElement, originalPattern)) {
            continue;
        }
    }
}

private boolean processFile(AntFTPFile file, String currentElement, String originalPattern) {
    boolean isValid = true;
    boolean traversesSymlinks = false;
    String relativePath = null;

    if (file.exists()) {
        relativePath = handleFileExistence(file);
        traversesSymlinks = file.isTraverseSymlinks();
    } else {
        isValid = false;
    }

    if (isValid) {
        currentElement = formatPath(relativePath);
        if (!isFollowSymlinks() && traversesSymlinks) {
            return true;
        }

        if (file.isDirectory()) {
            handleDirectory(file, currentElement);
        } else {
            handleFile(currentElement, originalPattern);
        }
    }
    return false;
}

private String handleFileExistence(AntFTPFile file) {
    forceRemoteSensitivityCheck();
    if (remoteSensitivityChecked && remoteSystemCaseSensitive && isFollowSymlinks()) {
        return file.getFastRelativePath();
    } else {
        try {
            return file.getRelativePath();
        } catch (IOException | BuildException e) {
            throw new BuildException(e, getLocation());
        }
    }
}

private String formatPath(String path) {
    return path.replace(remoteFileSep.charAt(0), File.separatorChar);
}

private void handleDirectory(AntFTPFile file, String currentElement) {
    if (isIncluded(currentElement) && !currentElement.isEmpty()) {
        accountForIncludedDir(currentElement, file, true);
    } else {
        if (!currentElement.isEmpty() && currentElement.charAt(currentElement.length() - 1) != File.separatorChar) {
            currentElement += File.separatorChar;
        }
        scandir(file.getAbsolutePath(), currentElement, true);
    }
}

private void handleFile(String currentElement, String originalPattern) {
    if (isCaseSensitive && originalPattern.equals(currentElement)) {
        accountForIncludedFile(currentElement);
    } else if (!isCaseSensitive && originalPattern.equalsIgnoreCase(currentElement)) {
        accountForIncludedFile(currentElement);
    }
}