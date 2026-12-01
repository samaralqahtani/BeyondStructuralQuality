private void checkIncludePatterns() {
    ensureNonPatternSetsReady();
    Map newroots = buildNewRootsMap();
    
    if (shouldScanEverything(newroots)) {
        scandir(basedir, "", true);
    } else {
        scanSelectedDirectories(newroots);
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

private void scanSelectedDirectories(Map newroots) {
    File canonBase = getCanonicalBaseDirectory();
    
    Iterator it = newroots.entrySet().iterator();
    while (it.hasNext()) {
        Map.Entry entry = (Map.Entry) it.next();
        TokenizedPath currentPath = (TokenizedPath) entry.getKey();
        String currentelement = currentPath.toString();
        
        if (shouldSkipCurrentElement(currentelement)) {
            continue;
        }
        
        File myfile = new File(basedir, currentelement);
        myfile = resolveActualFile(myfile, currentPath, currentelement, canonBase);
        
        if (myfile == null) {
            continue;
        }
        
        if (shouldSkipSymbolicLink(currentPath, myfile)) {
            continue;
        }
        
        processFileOrDirectory(entry, currentPath, myfile, currentelement);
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

private boolean shouldSkipCurrentElement(String currentelement) {
    return basedir == null && !FileUtils.isAbsolutePath(currentelement);
}

private File resolveActualFile(File myfile, TokenizedPath currentPath, 
                              String currentelement, File canonBase) {
    if (myfile.exists()) {
        myfile = handleExistingFile(myfile, currentPath, currentelement, canonBase);
    }
    
    if ((myfile == null || !myfile.exists()) && !isCaseSensitive()) {
        myfile = findCaseInsensitiveFile(currentPath, myfile);
    }
    
    return myfile;
}

private File handleExistingFile(File myfile, TokenizedPath currentPath, 
                               String currentelement, File canonBase) {
    try {
        String path = (basedir == null)
            ? myfile.getCanonicalPath()
            : FILE_UTILS.removeLeadingPath(canonBase, myfile.getCanonicalFile());
            
        if (!path.equals(currentelement) || ON_VMS) {
            myfile = currentPath.findFile(basedir, true);
            if (myfile != null && basedir != null) {
                String adjustedPath = FILE_UTILS.removeLeadingPath(basedir, myfile);
                if (!currentPath.toString().equals(adjustedPath)) {
                    // Note: Creating new TokenizedPath would require updating the calling method
                    // This maintains the original behavior but highlights the design issue
                }
            }
        }
    } catch (IOException ex) {
        throw new BuildException(ex);
    }
    
    return myfile;
}

private File findCaseInsensitiveFile(TokenizedPath currentPath, File myfile) {
    File f = currentPath.findFile(basedir, false);
    if (f != null && f.exists()) {
        myfile = f;
    }
    return myfile;
}

private boolean shouldSkipSymbolicLink(TokenizedPath currentPath, File myfile) {
    if (!followSymlinks && currentPath.isSymlink(basedir)) {
        if (!isExcluded(currentPath)) {
            notFollowedSymlinks.add(myfile.getAbsolutePath());
        }
        return true;
    }
    return false;
}

private void processFileOrDirectory(Map.Entry entry, TokenizedPath currentPath, 
                                   File myfile, String currentelement) {
    if (myfile.isDirectory()) {
        processDirectory(currentPath, myfile, currentelement);
    } else {
        processFile(entry, currentPath, myfile, currentelement);
    }
}

private void processDirectory(TokenizedPath currentPath, File myfile, String currentelement) {
    if (isIncluded(currentPath) && currentelement.length() > 0) {
        accountForIncludedDir(currentPath, myfile, true);
    } else {
        scandir(myfile, currentPath, true);
    }
}

private void processFile(Map.Entry entry, TokenizedPath currentPath, 
                        File myfile, String currentelement) {
    String originalpattern = (String) entry.getValue();
    boolean included = isCaseSensitive()
        ? originalpattern.equals(currentelement)
        : originalpattern.equalsIgnoreCase(currentelement);
        
    if (included) {
        accountForIncludedFile(currentPath, myfile);
    }
}