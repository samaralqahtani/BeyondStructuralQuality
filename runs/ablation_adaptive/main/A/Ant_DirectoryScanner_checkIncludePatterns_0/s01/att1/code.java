private void checkIncludePatterns() {
    ensureNonPatternSetsReady();
    Map<TokenizedPath, String> newroots = getNewRoots();

    if (newroots.containsKey(TokenizedPath.EMPTY_PATH) && basedir != null) {
        scandir(basedir, "", true);
    } else {
        scanDirectories(newroots);
    }
}

private Map<TokenizedPath, String> getNewRoots() {
    Map<TokenizedPath, String> newroots = new HashMap<>();

    for (TokenizedPath includePattern : includePatterns) {
        String pattern = includePattern.toString();
        if (!shouldSkipPattern(pattern)) {
            newroots.put(includePattern.rtrimWildcardTokens(), pattern);
        }
    }

    for (Map.Entry<String, TokenizedPath> entry : includeNonPatterns.entrySet()) {
        String pattern = entry.getKey();
        if (!shouldSkipPattern(pattern)) {
            newroots.put(entry.getValue(), pattern);
        }
    }

    return newroots;
}

private void scanDirectories(Map<TokenizedPath, String> newroots) {
    File canonBase = null;
    if (basedir != null) {
        try {
            canonBase = basedir.getCanonicalFile();
        } catch (IOException ex) {
            throw new BuildException(ex);
        }
    }

    for (Map.Entry<TokenizedPath, String> entry : newroots.entrySet()) {
        TokenizedPath currentPath = entry.getKey();
        String currentelement = currentPath.toString();
        if (basedir == null && !FileUtils.isAbsolutePath(currentelement)) {
            continue;
        }

        File myfile = handleFileExistence(canonBase, currentPath, currentelement);

        if ((myfile == null || !myfile.exists()) && !isCaseSensitive()) {
            myfile = handleCaseInsensitiveFile(currentPath, currentelement);
        }

        if (myfile != null && myfile.exists()) {
            handleSymlinksAndDirectories(myfile, currentPath, entry.getValue());
        }
    }
}

private File handleFileExistence(File canonBase, TokenizedPath currentPath, String currentelement) {
    File myfile = new File(basedir, currentelement);

    if (myfile.exists()) {
        try {
            String path = (basedir == null)
                    ? myfile.getCanonicalPath()
                    : FILE_UTILS.removeLeadingPath(canonBase, myfile.getCanonicalFile());
            if (!path.equals(currentelement) || ON_VMS) {
                myfile = adjustFileForVMS(currentPath, myfile, currentelement);
            }
        } catch (IOException ex) {
            throw new BuildException(ex);
        }
    }
    return myfile;
}

private File adjustFileForVMS(TokenizedPath currentPath, File myfile, String currentelement) {
    myfile = currentPath.findFile(basedir, true);
    if (myfile != null && basedir != null) {
        currentelement = FILE_UTILS.removeLeadingPath(basedir, myfile);
        if (!currentPath.toString().equals(currentelement)) {
            currentPath = new TokenizedPath(currentelement);
        }
    }
    return myfile;
}

private File handleCaseInsensitiveFile(TokenizedPath currentPath, String currentelement) {
    File myfile;
    File f = currentPath.findFile(basedir, false);
    if (f != null && f.exists()) {
        currentelement = (basedir == null)
                ? f.getAbsolutePath()
                : FILE_UTILS.removeLeadingPath(basedir, f);
        myfile = f;
        currentPath = new TokenizedPath(currentelement);
    }
    return myfile;
}

private void handleSymlinksAndDirectories(File myfile, TokenizedPath currentPath, String originalpattern) {
    if (!followSymlinks && currentPath.isSymlink(basedir)) {
        if (!isExcluded(currentPath)) {
            notFollowedSymlinks.add(myfile.getAbsolutePath());
        }
    } else if (myfile.isDirectory()) {
        handleDirectory(myfile, currentPath);
    } else {
        handleFile(myfile, currentPath, originalpattern);
    }
}

private void handleDirectory(File myfile, TokenizedPath currentPath) {
    String currentelement = currentPath.toString();
    if (isIncluded(currentPath) && currentelement.length() > 0) {
        accountForIncludedDir(currentPath, myfile, true);
    } else {
        scandir(myfile, currentPath, true);
    }
}

private void handleFile(File myfile, TokenizedPath currentPath, String originalpattern) {
    String currentelement = currentPath.toString();
    boolean included = isCaseSensitive()
            ? originalpattern.equals(currentelement)
            : originalpattern.equalsIgnoreCase(currentelement);
    if (included) {
        accountForIncludedFile(currentPath, myfile);
    }
}