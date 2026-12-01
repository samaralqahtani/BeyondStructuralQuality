private void checkIncludePatterns() {
    ensureNonPatternSetsReady();
    Map<TokenizedPath, String> newroots = prepareNewRoots();

    if (newroots.containsKey(TokenizedPath.EMPTY_PATH) && basedir != null) {
        scandir(basedir, "", true);
    } else {
        scanDirectories(newroots);
    }
}

private Map<TokenizedPath, String> prepareNewRoots() {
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

        File myfile = processFile(canonBase, currentPath, currentelement);
        if (myfile != null && myfile.exists()) {
            processDirectory(entry, currentPath, currentelement, myfile);
        }
    }
}

private File processFile(File canonBase, TokenizedPath currentPath, String currentelement) {
    File myfile = new File(basedir, currentelement);

    if (myfile.exists()) {
        myfile = checkCaseSensitiveFileSystem(canonBase, currentPath, myfile);
    }

    if ((myfile == null || !myfile.exists()) && !isCaseSensitive()) {
        myfile = checkCaseInsensitiveFileSystem(currentPath, myfile);
    }

    return myfile;
}

private File checkCaseSensitiveFileSystem(File canonBase, TokenizedPath currentPath, File myfile) {
    try {
        String path = (basedir == null)
                ? myfile.getCanonicalPath()
                : FILE_UTILS.removeLeadingPath(canonBase, myfile.getCanonicalFile());
        if (!path.equals(currentPath.toString()) || ON_VMS) {
            myfile = adjustFileForCaseSensitiveFileSystem(currentPath, myfile);
        }
    } catch (IOException ex) {
        throw new BuildException(ex);
    }
    return myfile;
}

private File adjustFileForCaseSensitiveFileSystem(TokenizedPath currentPath, File myfile) {
    myfile = currentPath.findFile(basedir, true);
    if (myfile != null && basedir != null) {
        String currentelement = FILE_UTILS.removeLeadingPath(basedir, myfile);
        if (!currentPath.toString().equals(currentelement)) {
            currentPath = new TokenizedPath(currentelement);
        }
    }
    return myfile;
}

private File checkCaseInsensitiveFileSystem(TokenizedPath currentPath, File myfile) {
    File f = currentPath.findFile(basedir, false);
    if (f != null && f.exists()) {
        String currentelement = (basedir == null)
                ? f.getAbsolutePath()
                : FILE_UTILS.removeLeadingPath(basedir, f);
        myfile = f;
        currentPath = new TokenizedPath(currentelement);
    }
    return myfile;
}

private void processDirectory(Map.Entry<TokenizedPath, String> entry, TokenizedPath currentPath, String currentelement, File myfile) {
    if (!followSymlinks && currentPath.isSymlink(basedir)) {
        if (!isExcluded(currentPath)) {
            notFollowedSymlinks.add(myfile.getAbsolutePath());
        }
    } else if (myfile.isDirectory()) {
        if (isIncluded(currentPath) && currentelement.length() > 0) {
            accountForIncludedDir(currentPath, myfile, true);
        } else {
            scandir(myfile, currentPath, true);
        }
    } else {
        checkIncludedFile(entry, currentPath, currentelement, myfile);
    }
}

private void checkIncludedFile(Map.Entry<TokenizedPath, String> entry, TokenizedPath currentPath, String currentelement, File myfile) {
    String originalpattern = entry.getValue();
    boolean included = isCaseSensitive()
            ? originalpattern.equals(currentelement)
            : originalpattern.equalsIgnoreCase(currentelement);
    if (included) {
        accountForIncludedFile(currentPath, myfile);
    }
}