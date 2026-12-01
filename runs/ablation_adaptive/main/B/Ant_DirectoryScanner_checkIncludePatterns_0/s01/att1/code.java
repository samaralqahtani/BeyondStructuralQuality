private void checkIncludePatterns() {
    ensureNonPatternSetsReady();
    Map<TokenizedPath, String> newRoots = getIncludePatternsRoots();

    if (newRoots.containsKey(TokenizedPath.EMPTY_PATH) && basedir != null) {
        scandir(basedir, "", true);
    } else {
        scanDirectories(newRoots);
    }
}

private Map<TokenizedPath, String> getIncludePatternsRoots() {
    Map<TokenizedPath, String> newRoots = new HashMap<>();

    for (TokenizedPattern includePattern : includePatterns) {
        String pattern = includePattern.toString();
        if (!shouldSkipPattern(pattern)) {
            newRoots.put(includePattern.rtrimWildcardTokens(), pattern);
        }
    }

    for (Map.Entry<String, TokenizedPath> entry : includeNonPatterns.entrySet()) {
        String pattern = entry.getKey();
        if (!shouldSkipPattern(pattern)) {
            newRoots.put(entry.getValue(), pattern);
        }
    }

    return newRoots;
}

private void scanDirectories(Map<TokenizedPath, String> newRoots) {
    File canonBase = getCanonicalBaseDir();

    for (Map.Entry<TokenizedPath, String> entry : newRoots.entrySet()) {
        TokenizedPath currentPath = entry.getKey();
        String currentElement = currentPath.toString();

        if (basedir == null && !FileUtils.isAbsolutePath(currentElement)) {
            continue;
        }

        File myFile = new File(basedir, currentElement);
        myFile = checkFileExistence(canonBase, currentPath, myFile);
        myFile = checkCaseSensitivity(currentPath, myFile);

        if (myFile != null && myFile.exists()) {
            processFile(currentPath, myFile, entry.getValue());
        }
    }
}

private File getCanonicalBaseDir() {
    File canonBase = null;
    if (basedir != null) {
        try {
            canonBase = basedir.getCanonicalFile();
        } catch (IOException ex) {
            throw new BuildException(ex);
        }
    }
    return canonBase;
}

private File checkFileExistence(File canonBase, TokenizedPath currentPath, File myFile) {
    if (myFile.exists()) {
        try {
            String path = (basedir == null)
                    ? myFile.getCanonicalPath()
                    : FILE_UTILS.removeLeadingPath(canonBase, myFile.getCanonicalFile());
            if (!path.equals(currentPath.toString()) || ON_VMS) {
                myFile = adjustFileToDiskCase(currentPath, myFile);
            }
        } catch (IOException ex) {
            throw new BuildException(ex);
        }
    }
    return myFile;
}

private File adjustFileToDiskCase(TokenizedPath currentPath, File myFile) {
    myFile = currentPath.findFile(basedir, true);
    if (myFile != null && basedir != null) {
        String currentElement = FILE_UTILS.removeLeadingPath(basedir, myFile);
        if (!currentPath.toString().equals(currentElement)) {
            currentPath = new TokenizedPath(currentElement);
        }
    }
    return myFile;
}

private File checkCaseSensitivity(TokenizedPath currentPath, File myFile) {
    if ((myFile == null || !myFile.exists()) && !isCaseSensitive()) {
        File f = currentPath.findFile(basedir, false);
        if (f != null && f.exists()) {
            String currentElement = (basedir == null)
                    ? f.getAbsolutePath()
                    : FILE_UTILS.removeLeadingPath(basedir, f);
            myFile = f;
            currentPath = new TokenizedPath(currentElement);
        }
    }
    return myFile;
}

private void processFile(TokenizedPath currentPath, File myFile, String originalPattern) {
    if (!followSymlinks && currentPath.isSymlink(basedir)) {
        if (!isExcluded(currentPath)) {
            notFollowedSymlinks.add(myFile.getAbsolutePath());
        }
    } else if (myFile.isDirectory()) {
        processDirectory(currentPath, myFile);
    } else {
        processNonDirectoryFile(currentPath, myFile, originalPattern);
    }
}

private void processDirectory(TokenizedPath currentPath, File myFile) {
    String currentElement = currentPath.toString();
    if (isIncluded(currentPath) && currentElement.length() > 0) {
        accountForIncludedDir(currentPath, myFile, true);
    } else {
        scandir(myFile, currentPath, true);
    }
}

private void processNonDirectoryFile(TokenizedPath currentPath, File myFile, String originalPattern) {
    boolean included = isCaseSensitive()
            ? originalPattern.equals(currentPath.toString())
            : originalPattern.equalsIgnoreCase(currentPath.toString());
    if (included) {
        accountForIncludedFile(currentPath, myFile);
    }
}