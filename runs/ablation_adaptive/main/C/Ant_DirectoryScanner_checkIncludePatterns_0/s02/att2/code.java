private void checkIncludePatterns() {
    ensureNonPatternSetsReady();
    Map newroots = prepareNewRoots();

    if (newroots.containsKey(TokenizedPath.EMPTY_PATH) && basedir != null) {
        scandir(basedir, "", true);
    } else {
        scanDirectories(newroots);
    }
}

private Map prepareNewRoots() {
    Map newroots = new HashMap();

    for (int i = 0; i < includePatterns.length; i++) {
        String pattern = includePatterns[i].toString();
        if (!shouldSkipPattern(pattern)) {
            newroots.put(includePatterns[i].rtrimWildcardTokens(), pattern);
        }
    }

    for (Iterator iter = includeNonPatterns.entrySet().iterator(); iter.hasNext();) {
        Map.Entry entry = (Map.Entry) iter.next();
        String pattern = (String) entry.getKey();
        if (!shouldSkipPattern(pattern)) {
            newroots.put((TokenizedPath) entry.getValue(), pattern);
        }
    }

    return newroots;
}

private void scanDirectories(Map newroots) {
    File canonBase = null;
    if (basedir != null) {
        try {
            canonBase = basedir.getCanonicalFile();
        } catch (IOException ex) {
            throw new BuildException(ex);
        }
    }

    for (Iterator it = newroots.entrySet().iterator(); it.hasNext();) {
        Map.Entry entry = (Map.Entry) it.next();
        TokenizedPath currentPath = (TokenizedPath) entry.getKey();
        String currentElement = currentPath.toString();
        if (basedir == null && !FileUtils.isAbsolutePath(currentElement)) {
            continue;
        }

        File myFile = new File(basedir, currentElement);
        myFile = checkFileExistence(canonBase, currentPath, myFile);
        myFile = checkCaseSensitivity(currentPath, myFile);

        if (myFile != null && myFile.exists()) {
            processFile(currentPath, entry, myFile);
        }
    }
}

private File checkFileExistence(File canonBase, TokenizedPath currentPath, File myFile) {
    if (myFile.exists()) {
        try {
            String path = (basedir == null)
                    ? myFile.getCanonicalPath()
                    : FILE_UTILS.removeLeadingPath(canonBase, myFile.getCanonicalFile());
            if (!path.equals(currentPath.toString()) || ON_VMS) {
                myFile = currentPath.findFile(basedir, true);
                if (myFile != null && basedir != null) {
                    String currentElement = FILE_UTILS.removeLeadingPath(basedir, myFile);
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

private void processFile(TokenizedPath currentPath, Map.Entry entry, File myFile) {
    if (!followSymlinks && currentPath.isSymlink(basedir)) {
        if (!isExcluded(currentPath)) {
            notFollowedSymlinks.add(myFile.getAbsolutePath());
        }
    } else if (myFile.isDirectory()) {
        if (isIncluded(currentPath) && !currentPath.toString().isEmpty()) {
            accountForIncludedDir(currentPath, myFile, true);
        } else {
            scandir(myFile, currentPath, true);
        }
    } else {
        String originalPattern = (String) entry.getValue();
        boolean included = isCaseSensitive()
                ? originalPattern.equals(currentPath.toString())
                : originalPattern.equalsIgnoreCase(currentPath.toString());
        if (included) {
            accountForIncludedFile(currentPath, myFile);
        }
    }
}