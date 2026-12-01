private void checkIncludePatterns() {
    ensureNonPatternSetsReady();
    Map newRoots = collectNewRoots();

    if (shouldScanEverything(newRoots)) {
        scandir(basedir, "", true);
    } else {
        scanMatchingDirectories(newRoots);
    }
}

private Map collectNewRoots() {
    Map newRoots = new HashMap();

    for (TokenizedPattern includePattern : includePatterns) {
        String pattern = includePattern.toString();
        if (!shouldSkipPattern(pattern)) {
            newRoots.put(includePattern.rtrimWildcardTokens(), pattern);
        }
    }

    for (Iterator iter = includeNonPatterns.entrySet().iterator(); iter.hasNext(); ) {
        Map.Entry entry = (Map.Entry) iter.next();
        String pattern = (String) entry.getKey();
        if (!shouldSkipPattern(pattern)) {
            newRoots.put((TokenizedPath) entry.getValue(), pattern);
        }
    }

    return newRoots;
}

private boolean shouldScanEverything(Map newRoots) {
    return newRoots.containsKey(TokenizedPath.EMPTY_PATH) && basedir != null;
}

private void scanMatchingDirectories(Map newRoots) {
    File canonBase = getCanonicalBaseDir();

    for (Iterator it = newRoots.entrySet().iterator(); it.hasNext(); ) {
        Map.Entry entry = (Map.Entry) it.next();
        TokenizedPath currentPath = (TokenizedPath) entry.getKey();
        String currentElement = currentPath.toString();

        if (shouldSkipAbsolutePathCheck(currentElement)) {
            continue;
        }

        File myFile = resolveFile(currentPath, currentElement, canonBase);

        if (myFile != null && myFile.exists()) {
            processFileOrDirectory(entry, currentPath, currentElement, myFile);
        }
    }
}

private File getCanonicalBaseDir() {
    if (basedir == null) {
        return null;
    }
    try {
        return basedir.getCanonicalFile();
    } catch (IOException ex) {
        throw new BuildException(ex);
    }
}

private boolean shouldSkipAbsolutePathCheck(String currentElement) {
    return basedir == null && !FileUtils.isAbsolutePath(currentElement);
}

private File resolveFile(TokenizedPath currentPath, String currentElement, File canonBase) {
    File myFile = new File(basedir, currentElement);

    if (myFile.exists()) {
        myFile = resolveCaseInsensitiveFile(currentPath, currentElement, canonBase, myFile);
    } else if (!isCaseSensitive()) {
        myFile = resolveCaseInsensitiveFileWithoutBaseDir(currentPath);
    }

    return myFile;
}

private File resolveCaseInsensitiveFile(TokenizedPath currentPath, String currentElement, File canonBase, File myFile) {
    try {
        String path = (basedir == null)
                ? myFile.getCanonicalPath()
                : FILE_UTILS.removeLeadingPath(canonBase, myFile.getCanonicalFile());

        if (!path.equals(currentElement) || ON_VMS) {
            myFile = currentPath.findFile(basedir, true);
            if (myFile != null && basedir != null) {
                currentElement = FILE_UTILS.removeLeadingPath(basedir, myFile);
                if (!currentPath.toString().equals(currentElement)) {
                    currentPath = new TokenizedPath(currentElement);
                }
            }
        }
    } catch (IOException ex) {
        throw new BuildException(ex);
    }
    return myFile;
}

private File resolveCaseInsensitiveFileWithoutBaseDir(TokenizedPath currentPath) {
    File f = currentPath.findFile(basedir, false);
    if (f != null && f.exists()) {
        String currentElement = (basedir == null)
                ? f.getAbsolutePath()
                : FILE_UTILS.removeLeadingPath(basedir, f);
        currentPath = new TokenizedPath(currentElement);
        return f;
    }
    return null;
}

private void processFileOrDirectory(Map.Entry entry, TokenizedPath currentPath, String currentElement, File myFile) {
    if (!followSymlinks && currentPath.isSymlink(basedir)) {
        handleSymlink(currentPath, myFile);
        return;
    }

    if (myFile.isDirectory()) {
        processDirectory(currentPath, currentElement, myFile);
    } else {
        processFile(entry, currentPath, currentElement, myFile);
    }
}

private void handleSymlink(TokenizedPath currentPath, File myFile) {
    if (!isExcluded(currentPath)) {
        notFollowedSymlinks.add(myFile.getAbsolutePath());
    }
}

private void processDirectory(TokenizedPath currentPath, String currentElement, File myFile) {
    if (isIncluded(currentPath) && currentElement.length() > 0) {
        accountForIncludedDir(currentPath, myFile, true);
    } else {
        scandir(myFile, currentPath, true);
    }
}

private void processFile(Map.Entry entry, TokenizedPath currentPath, String currentElement, File myFile) {
    String originalPattern = (String) entry.getValue();
    boolean included = isCaseSensitive()
            ? originalPattern.equals(currentElement)
            : originalPattern.equalsIgnoreCase(currentElement);

    if (included) {
        accountForIncludedFile(currentPath, myFile);
    }
}