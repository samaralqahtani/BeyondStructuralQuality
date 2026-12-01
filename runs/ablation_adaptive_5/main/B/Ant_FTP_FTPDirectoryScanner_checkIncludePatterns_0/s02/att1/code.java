private void checkIncludePatterns() {
    Hashtable includeRoots = createIncludeRoots();
    AntFTPFile baseFTPFile = createBaseFTPFile();

    rootPath = baseFTPFile.getAbsolutePath();

    if (includeRoots.containsKey("")) {
        scandir(rootPath, "", true);
        return;
    }

    Enumeration roots = includeRoots.keys();
    while (roots.hasMoreElements()) {
        String currentElement = (String) roots.nextElement();
        String originalPattern = (String) includeRoots.get(currentElement);
        scanIncludeRoot(baseFTPFile, currentElement, originalPattern);
    }
}

private Hashtable createIncludeRoots() {
    Hashtable includeRoots = new Hashtable();

    for (int i = 0; i < includes.length; i++) {
        String root = SelectorUtils.rtrimWildcardTokens(includes[i]);
        includeRoots.put(root, includes[i]);
    }

    return includeRoots;
}

private AntFTPFile createBaseFTPFile() {
    if (remotedir == null) {
        try {
            remotedir = ftp.printWorkingDirectory();
        } catch (IOException e) {
            throw new BuildException(
                "could not read current ftp directory", getLocation());
        }
    }

    return new AntFTPRootFile(ftp, remotedir);
}

private void scanIncludeRoot(AntFTPFile baseFTPFile,
                             String currentElement,
                             String originalPattern) {
    AntFTPFile file = new AntFTPFile(baseFTPFile, currentElement);

    if (!file.exists()) {
        return;
    }

    forceRemoteSensitivityCheck();

    if (canUseFastRelativePath()) {
        processIncludeRoot(file, file.getFastRelativePath(),
                           originalPattern, false);
        return;
    }

    processCheckedIncludeRoot(file, originalPattern);
}

private boolean canUseFastRelativePath() {
    return remoteSensitivityChecked
        && remoteSystemCaseSensitive
        && isFollowSymlinks();
}

private void processCheckedIncludeRoot(AntFTPFile file,
                                       String originalPattern) {
    String path;
    boolean traversesSymlinks;

    try {
        path = file.getRelativePath();
        traversesSymlinks = file.isTraverseSymlinks();
    } catch (IOException e) {
        throw new BuildException(e, getLocation());
    } catch (BuildException e) {
        return;
    }

    processIncludeRoot(file, path, originalPattern, traversesSymlinks);
}

private void processIncludeRoot(AntFTPFile file,
                                String path,
                                String originalPattern,
                                boolean traversesSymlinks) {
    String currentElement =
        path.replace(remoteFileSep.charAt(0), File.separatorChar);

    if (!isFollowSymlinks() && traversesSymlinks) {
        return;
    }

    if (file.isDirectory()) {
        processIncludeDirectory(file, currentElement);
    } else if (matchesOriginalPattern(originalPattern, currentElement)) {
        accountForIncludedFile(currentElement);
    }
}

private void processIncludeDirectory(AntFTPFile directory,
                                     String currentElement) {
    if (currentElement.length() > 0 && isIncluded(currentElement)) {
        accountForIncludedDir(currentElement, directory, true);
        return;
    }

    scandir(directory.getAbsolutePath(),
            appendFileSeparator(currentElement), true);
}

private String appendFileSeparator(String path) {
    if (path.length() == 0
        || path.charAt(path.length() - 1) == File.separatorChar) {
        return path;
    }

    return path + File.separatorChar;
}

private boolean matchesOriginalPattern(String originalPattern,
                                       String currentElement) {
    if (isCaseSensitive) {
        return originalPattern.equals(currentElement);
    }

    return originalPattern.equalsIgnoreCase(currentElement);
}