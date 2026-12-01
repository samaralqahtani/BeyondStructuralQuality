private void checkIncludePatterns() {
    Map<String, String> newRoots = prepareIncludePatterns();
    initializeRemoteDirectory();

    AntFTPFile baseFTPFile = new AntFTPRootFile(ftp, remotedir);
    rootPath = baseFTPFile.getAbsolutePath();

    if (newRoots.containsKey("")) {
        // Scan everything if the root is included
        scandir(rootPath, "", true);
    } else {
        scanMatchingDirectories(newRoots, baseFTPFile);
    }
}

private Map<String, String> prepareIncludePatterns() {
    Map<String, String> newRoots = new HashMap<>();
    for (String include : includes) {
        String trimmedPattern = SelectorUtils.rtrimWildcardTokens(include);
        newRoots.put(trimmedPattern, include);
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

private void scanMatchingDirectories(Map<String, String> newRoots, AntFTPFile baseFTPFile) {
    for (Map.Entry<String, String> entry : newRoots.entrySet()) {
        String currentElement = entry.getKey();
        String originalPattern = entry.getValue();

        AntFTPFile currentFile = new AntFTPFile(baseFTPFile, currentElement);
        if (!processFile(currentFile, currentElement, originalPattern)) {
            continue;
        }

        String relativePath = currentFile.getFastRelativePath().replace(remoteFileSep.charAt(0), File.separatorChar);

        if (!isFollowSymlinks() && currentFile.isTraverseSymlinks()) {
            continue;
        }

        if (currentFile.isDirectory()) {
            processDirectory(currentFile, relativePath);
        } else {
            processFileMatch(relativePath, originalPattern);
        }
    }
}

private boolean processFile(AntFTPFile file, String currentElement, String originalPattern) {
    if (!file.exists()) {
        return false;
    }

    forceRemoteSensitivityCheck();

    if (!remoteSensitivityChecked || !remoteSystemCaseSensitive || !isFollowSymlinks()) {
        try {
            file.getRelativePath();
        } catch (IOException | BuildException e) {
            return false;
        }
    }

    return true;
}

private void processDirectory(AntFTPFile directory, String relativePath) {
    if (isIncluded(relativePath) && !relativePath.isEmpty()) {
        accountForIncludedDir(relativePath, directory, true);
    } else {
        if (!relativePath.isEmpty() && relativePath.charAt(relativePath.length() - 1) != File.separatorChar) {
            relativePath += File.separatorChar;
        }
        scandir(directory.getAbsolutePath(), relativePath, true);
    }
}

private void processFileMatch(String relativePath, String originalPattern) {
    if (isCaseSensitive && originalPattern.equals(relativePath)) {
        accountForIncludedFile(relativePath);
    } else if (!isCaseSensitive && originalPattern.equalsIgnoreCase(relativePath)) {
        accountForIncludedFile(relativePath);
    }
}