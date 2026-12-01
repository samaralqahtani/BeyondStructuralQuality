private void checkIncludePatterns() {
    ensureNonPatternSetsReady();
    Map newroots = buildNewRootsMap();
    
    if (shouldScanEverything(newroots)) {
        scandir(basedir, "", true);
    } else {
        processRoots(newroots);
    }
}

private Map buildNewRootsMap() {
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

private boolean shouldScanEverything(Map newroots) {
    return newroots.containsKey(TokenizedPath.EMPTY_PATH) && basedir != null;
}

private void processRoots(Map newroots) {
    File canonBase = getCanonicalBase();
    
    Iterator it = newroots.entrySet().iterator();
    while (it.hasNext()) {
        Map.Entry entry = (Map.Entry) it.next();
        TokenizedPath currentPath = (TokenizedPath) entry.getKey();
        String currentelement = currentPath.toString();
        
        if (shouldSkipCurrentElement(currentelement)) {
            continue;
        }
        
        File myfile = new File(basedir, currentelement);
        myfile = resolveFileCase(myfile, currentPath, currentelement, canonBase);
        currentelement = updateCurrentElement(myfile, currentPath, currentelement, canonBase);
        currentPath = updateCurrentPath(currentPath, currentelement);
        
        if (myfile != null && myfile.exists()) {
            if (shouldSkipSymlink(currentPath, myfile)) {
                continue;
            }
            
            processExistingFile(myfile, currentPath, currentelement, entry);
        }
    }
}

private File getCanonicalBase() {
    if (basedir == null) {
        return null;
    }
    
    try {
        return basedir.getCanonicalFile();
    } catch (IOException ex) {
        throw new BuildException(ex);
    }
}

private boolean shouldSkipCurrentElement(String currentelement) {
    return basedir == null && !FileUtils.isAbsolutePath(currentelement);
}

private File resolveFileCase(File myfile, TokenizedPath currentPath, String currentelement, File canonBase) {
    if (myfile.exists()) {
        myfile = handleExistingFile(myfile, currentPath, currentelement, canonBase);
    }
    
    if ((myfile == null || !myfile.exists()) && !isCaseSensitive()) {
        myfile = handleNonCaseSensitiveFile(myfile, currentPath);
    }
    
    return myfile;
}

private File handleExistingFile(File myfile, TokenizedPath currentPath, String currentelement, File canonBase) {
    try {
        String path = (basedir == null)
            ? myfile.getCanonicalPath()
            : FILE_UTILS.removeLeadingPath(canonBase, myfile.getCanonicalFile());
            
        if (!path.equals(currentelement) || ON_VMS) {
            myfile = currentPath.findFile(basedir, true);
        }
    } catch (IOException ex) {
        throw new BuildException(ex);
    }
    
    return myfile;
}

private File handleNonCaseSensitiveFile(File myfile, TokenizedPath currentPath) {
    File f = currentPath.findFile(basedir, false);
    if (f != null && f.exists()) {
        myfile = f;
    }
    return myfile;
}

private String updateCurrentElement(File myfile, TokenizedPath currentPath, String currentelement, File canonBase) {
    if (myfile != null && myfile.exists() && basedir != null) {
        try {
            currentelement = FILE_UTILS.removeLeadingPath(basedir, myfile);
        } catch (Exception e) {
            // Keep original currentelement
        }
    }
    return currentelement;
}

private TokenizedPath updateCurrentPath(TokenizedPath currentPath, String currentelement) {
    if (!currentPath.toString().equals(currentelement)) {
        return new TokenizedPath(currentelement);
    }
    return currentPath;
}

private boolean shouldSkipSymlink(TokenizedPath currentPath, File myfile) {
    if (!followSymlinks && currentPath.isSymlink(basedir)) {
        if (!isExcluded(currentPath)) {
            notFollowedSymlinks.add(myfile.getAbsolutePath());
        }
        return true;
    }
    return false;
}

private void processExistingFile(File myfile, TokenizedPath currentPath, String currentelement, Map.Entry entry) {
    if (myfile.isDirectory()) {
        processDirectory(myfile, currentPath, currentelement);
    } else {
        processFile(myfile, currentPath, currentelement, entry);
    }
}

private void processDirectory(File myfile, TokenizedPath currentPath, String currentelement) {
    if (isIncluded(currentPath) && currentelement.length() > 0) {
        accountForIncludedDir(currentPath, myfile, true);
    } else {
        scandir(myfile, currentPath, true);
    }
}

private void processFile(File myfile, TokenizedPath currentPath, String currentelement, Map.Entry entry) {
    String originalpattern = (String) entry.getValue();
    boolean included = isCaseSensitive()
        ? originalpattern.equals(currentelement)
        : originalpattern.equalsIgnoreCase(currentelement);
        
    if (included) {
        accountForIncludedFile(currentPath, myfile);
    }
}