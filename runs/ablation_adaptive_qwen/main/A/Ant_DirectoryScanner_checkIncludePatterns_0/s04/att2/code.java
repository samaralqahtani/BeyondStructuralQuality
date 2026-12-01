private void checkIncludePatterns() {
    ensureNonPatternSetsReady();
    Map newroots = buildIncludePatternMap();
    
    if (shouldScanAllDirectories(newroots)) {
        scandir(basedir, "", true);
    } else {
        scanSpecificDirectories(newroots);
    }
}

private Map buildIncludePatternMap() {
    Map newroots = new HashMap();

    // Add include patterns without wildcard tokens
    for (int i = 0; i < includePatterns.length; i++) {
        String pattern = includePatterns[i].toString();
        if (!shouldSkipPattern(pattern)) {
            newroots.put(includePatterns[i].rtrimWildcardTokens(), pattern);
        }
    }
    
    // Add non-pattern entries
    for (Iterator iter = includeNonPatterns.entrySet().iterator(); iter.hasNext(); ) {
        Map.Entry entry = (Map.Entry) iter.next();
        String pattern = (String) entry.getKey();
        if (!shouldSkipPattern(pattern)) {
            newroots.put((TokenizedPath) entry.getValue(), pattern);
        }
    }
    
    return newroots;
}

private boolean shouldScanAllDirectories(Map newroots) {
    return newroots.containsKey(TokenizedPath.EMPTY_PATH) && basedir != null;
}

private void scanSpecificDirectories(Map newroots) {
    File canonBase = getCanonicalBaseDirectory();
    Iterator it = newroots.entrySet().iterator();

    while (it.hasNext()) {
        Map.Entry entry = (Map.Entry) it.next();
        TokenizedPath currentPath = (TokenizedPath) entry.getKey();
        String currentelement = currentPath.toString();
        
        if (shouldSkipPath(currentelement)) {
            continue;
        }
        
        File myfile = new File(basedir, currentelement);
        myfile = resolveActualFile(currentPath, myfile, canonBase);
        myfile = handleCaseInsensitiveFile(currentPath, myfile, currentelement);
        
        if (myfile != null && myfile.exists()) {
            processExistingFile(currentPath, myfile, entry, canonBase);
        }
    }
}

private File getCanonicalBaseDirectory() {
    if (basedir == null) {
        return null;
    }
    
    try {
        return basedir.getCanonicalFile();
    } catch (IOException ex) {
        throw new BuildException(ex);
    }
}

private boolean shouldSkipPath(String currentelement) {
    return basedir == null && !FileUtils.isAbsolutePath(currentelement);
}

private File resolveActualFile(TokenizedPath currentPath, File myfile, File canonBase) {
    if (myfile.exists()) {
        try {
            String path = (basedir == null) 
                ? myfile.getCanonicalPath()
                : FILE_UTILS.removeLeadingPath(canonBase, myfile.getCanonicalFile());
                
            if (!path.equals(currentelement) || ON_VMS) {
                myfile = currentPath.findFile(basedir, true);
                if (myfile != null && basedir != null) {
                    String adjustedPath = FILE_UTILS.removeLeadingPath(basedir, myfile);
                    if (!currentPath.toString().equals(adjustedPath)) {
                        // Path adjustment handled in calling method if needed
                    }
                }
            }
        } catch (IOException ex) {
            throw new BuildException(ex);
        }
    }
    return myfile;
}

private File handleCaseInsensitiveFile(TokenizedPath currentPath, File myfile, String currentelement) {
    if ((myfile == null || !myfile.exists()) && !isCaseSensitive()) {
        File f = currentPath.findFile(basedir, false);
        if (f != null && f.exists()) {
            myfile = f;
        }
    }
    return myfile;
}

private void processExistingFile(TokenizedPath currentPath, File myfile, Map.Entry entry, File canonBase) {
    if (!followSymlinks && currentPath.isSymlink(basedir)) {
        handleSymlink(currentPath, myfile);
        return;
    }
    
    if (myfile.isDirectory()) {
        processDirectory(currentPath, myfile);
    } else {
        processFile(currentPath, myfile, entry);
    }
}

private void handleSymlink(TokenizedPath currentPath, File myfile) {
    if (!isExcluded(currentPath)) {
        notFollowedSymlinks.add(myfile.getAbsolutePath());
    }
}

private void processDirectory(TokenizedPath currentPath, File myfile) {
    String currentelement = currentPath.toString();
    if (isIncluded(currentPath) && currentelement.length() > 0) {
        accountForIncludedDir(currentPath, myfile, true);
    } else {
        scandir(myfile, currentPath, true);
    }
}

private void processFile(TokenizedPath currentPath, File myfile, Map.Entry entry) {
    String originalpattern = (String) entry.getValue();
    String currentelement = currentPath.toString();
    
    boolean included = isCaseSensitive()
        ? originalpattern.equals(currentelement)
        : originalpattern.equalsIgnoreCase(currentelement);
        
    if (included) {
        accountForIncludedFile(currentPath, myfile);
    }
}