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

    for (TokenizedPattern pattern : includePatterns) {
        String patternStr = pattern.toString();
        if (!shouldSkipPattern(patternStr)) {
            newRoots.put(pattern.rtrimWildcardTokens(), patternStr);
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

        if (shouldSkipAbsolutePath(currentElement)) {
            continue;
        }

        File myFile = resolveFile(currentPath, currentElement, canonBase);

        if (myFile != null && myFile.exists()) {
            handleExistingFile(entry, currentPath, currentElement, myFile);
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

private boolean shouldSkipAbsolutePath(String currentElement) {
    return basedir == null && !FileUtils.isAbsolutePath(currentElement);
}

private File resolveFile(TokenizedPath currentPath, String currentElement, File canonBase) {
    File myFile = new File(basedir, currentElement);

    if (myFile.exists()) {
        myFile = resolveCaseInsensitiveFile(currentPath, currentElement, canonBase, myFile);
    } else if (!isCaseSensitive()) {
        myFile = resolveCaseInsensitivePath(currentPath);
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

private File resolveCaseInsensitivePath(TokenizedPath currentPath) {
    File file = currentPath.findFile(basedir, false);
    if (file != null && file.exists()) {
        String currentElement = (basedir == null)
            ? file.getAbsolutePath()
            : FILE_UTILS.removeLeadingPath(basedir, file);
        currentPath = new TokenizedPath(currentElement);
    }
    return file;
}

private void handleExistingFile(Map.Entry entry, TokenizedPath currentPath, String currentElement, File myFile) {
    if (!followSymlinks && currentPath.isSymlink(basedir)) {
        handleSymlink(currentPath, myFile);
    } else if (myFile.isDirectory()) {
        handleDirectory(currentPath, currentElement, myFile);
    } else {
        handleFile(entry, currentPath, currentElement, myFile);
    }
}

private void handleSymlink(TokenizedPath currentPath, File myFile) {
    if (!isExcluded(currentPath)) {
        notFollowedSymlinks.add(myFile.getAbsolutePath());
    }
}

private void handleDirectory(TokenizedPath currentPath, String currentElement, File myFile) {
    if (isIncluded(currentPath) && currentElement.length() > 0) {
        accountForIncludedDir(currentPath, myFile, true);
    } else {
        scandir(myFile, currentPath, true);
    }
}

private void handleFile(Map.Entry entry, TokenizedPath currentPath, String currentElement, File myFile) {
    String originalPattern = (String) entry.getValue();
    boolean included = isCaseSensitive()
        ? originalPattern.equals(currentElement)
        : originalPattern.equalsIgnoreCase(currentElement);

    if (included) {
        accountForIncludedFile(currentPath, myFile);
    }
}