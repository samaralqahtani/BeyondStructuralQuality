private void checkIncludePatterns() {
    Hashtable<String, String> newRoots = extractRootPatterns();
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

private Hashtable<String, String> extractRootPatterns() {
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
    String path = null;

    if (file.exists()) {
        path = resolveFilePath(file);
        if (path == null) {
            return false;
        }
        traversesSymlinks = file.isTraverseSymlinks();
    } else {
        isValid = false;
    }

    if (isValid) {
        currentElement = normalizePath(path);
        if (!isFollowSymlinks() && traversesSymlinks) {
            return true;
        }
        processDirectoryOrFile(file, currentElement, originalPattern);
    }
    return false;
}

private String resolveFilePath(AntFTPFile file) {
    try {
        forceRemoteSensitivityCheck();
        if (remoteSensitivityChecked && remoteSystemCaseSensitive && isFollowSymlinks()) {
            return file.getFastRelativePath();
        } else {
            return file.getRelativePath();
        }
    } catch (IOException | BuildException e) {
        return null;
    }
}

private String normalizePath(String path) {
    return path.replace(remoteFileSep.charAt(0), File.separatorChar);
}

private void processDirectoryOrFile(AntFTPFile file, String currentElement, String originalPattern) {
    if (file.isDirectory()) {
        processDirectory(file, currentElement);
    } else {
        processFileMatch(currentElement, originalPattern);
    }
}

private void processDirectory(AntFTPFile file, String currentElement) {
    if (isIncluded(currentElement) && currentElement.length() > 0) {
        accountForIncludedDir(currentElement, file, true);
    } else {
        if (currentElement.length() > 0 && currentElement.charAt(currentElement.length() - 1) != File.separatorChar) {
            currentElement += File.separatorChar;
        }
        scandir(file.getAbsolutePath(), currentElement, true);
    }
}

private void processFileMatch(String currentElement, String originalPattern) {
    if (isCaseSensitive && originalPattern.equals(currentElement)) {
        accountForIncludedFile(currentElement);
    } else if (!isCaseSensitive && originalPattern.equalsIgnoreCase(currentElement)) {
        accountForIncludedFile(currentElement);
    }
}