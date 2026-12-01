private void checkIncludePatterns() {
    ensureNonPatternSetsReady();
    Map newRoots = getNewRoots();

    if (newRoots.containsKey(TokenizedPath.EMPTY_PATH) && basedir != null) {
        scandir(basedir, "", true);
    } else {
        scanDirectories(newRoots);
    }
}

private Map getNewRoots() {
    Map newRoots = new HashMap();
    addIncludePatternsToNewRoots(newRoots);
    addIncludeNonPatternsToNewRoots(newRoots);
    return newRoots;
}

private void addIncludePatternsToNewRoots(Map newRoots) {
    for (int i = 0; i < includePatterns.length; i++) {
        String pattern = includePatterns[i].toString();
        if (!shouldSkipPattern(pattern)) {
            newRoots.put(includePatterns[i].rtrimWildcardTokens(), pattern);
        }
    }
}

private void addIncludeNonPatternsToNewRoots(Map newRoots) {
    for (Iterator it = includeNonPatterns.entrySet().iterator(); it.hasNext();) {
        Map.Entry entry = (Map.Entry) it.next();
        String pattern = (String) entry.getKey();
        if (!shouldSkipPattern(pattern)) {
            newRoots.put(entry.getValue(), pattern);
        }
    }
}

private void scanDirectories(Map newRoots) {
    File canonBase = getCanonBase();
    for (Iterator it = newRoots.entrySet().iterator(); it.hasNext();) {
        Map.Entry entry = (Map.Entry) it.next();
        TokenizedPath currentPath = (TokenizedPath) entry.getKey();
        String currentElement = currentPath.toString();
        if (basedir == null && !FileUtils.isAbsolutePath(currentElement)) {
            continue;
        }
        File myFile = new File(basedir, currentElement);
        myFile = checkFileExistence(canonBase, currentPath, currentElement, myFile);
        myFile = checkCaseSensitivity(currentPath, currentElement, myFile);
        if (myFile != null && myFile.exists()) {
            processFile(canonBase, entry, currentPath, currentElement, myFile);
        }
    }
}

private File getCanonBase() {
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

private File checkFileExistence(File canonBase, TokenizedPath currentPath, String currentElement, File myFile) {
    if (myFile.exists()) {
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
    }
    return myFile;
}

private File checkCaseSensitivity(TokenizedPath currentPath, String currentElement, File myFile) {
    if ((myFile == null || !myFile.exists()) && !isCaseSensitive()) {
        File f = currentPath.findFile(basedir, false);
        if (f != null && f.exists()) {
            currentElement = (basedir == null)
                    ? f.getAbsolutePath()
                    : FILE_UTILS.removeLeadingPath(basedir, f);
            myFile = f;
            currentPath = new TokenizedPath(currentElement);
        }
    }
    return myFile;
}

private void processFile(File canonBase, Map.Entry entry, TokenizedPath currentPath, String currentElement, File myFile) {
    if (!followSymlinks && currentPath.isSymlink(basedir)) {
        if (!isExcluded(currentPath)) {
            notFollowedSymlinks.add(myFile.getAbsolutePath());
        }
    } else if (myFile.isDirectory()) {
        if (isIncluded(currentPath) && currentElement.length() > 0) {
            accountForIncludedDir(currentPath, myFile, true);
        } else {
            scandir(myFile, currentPath, true);
        }
    } else {
        String originalPattern = (String) entry.getValue();
        boolean included = isCaseSensitive()
                ? originalPattern.equals(currentElement)
                : originalPattern.equalsIgnoreCase(currentElement);
        if (included) {
            accountForIncludedFile(currentPath, myFile);
        }
    }
}