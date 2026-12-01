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

    // put in the newroots map the include patterns without
    // wildcard tokens
    for (int i = 0; i < includePatterns.length; i++) {
        String pattern = includePatterns[i].toString();
        if (!shouldSkipPattern(pattern)) {
            newroots.put(includePatterns[i].rtrimWildcardTokens(), pattern);
        }
    }
    
    for (Iterator iter = includeNonPatterns.entrySet().iterator();
         iter.hasNext(); ) {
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
    File canonBase = getCanonicalBaseDir();
    Iterator it = newroots.entrySet().iterator();

    while (it.hasNext()) {
        Map.Entry entry = (Map.Entry) it.next();
        TokenizedPath currentPath = (TokenizedPath) entry.getKey();
        String currentelement = currentPath.toString();
        
        if (shouldSkipCurrentElement(currentelement)) {
            continue;
        }
        
        File myfile = new File(basedir, currentelement);
        myfile = resolveFileCase(myfile, currentPath, canonBase);
        
        if (myfile != null && myfile.exists()) {
            if (shouldSkipSymlink(currentPath, myfile)) {
                continue;
            }
            
            processExistingFile(myfile, currentPath, currentelement, entry);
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

private boolean shouldSkipCurrentElement(String currentelement) {
    return basedir == null && !FileUtils.isAbsolutePath(currentelement);
}

private File resolveFileCase(File myfile, TokenizedPath currentPath, File canonBase) {
    if (myfile.exists()) {
        myfile = handleExistingFile(myfile, currentPath, canonBase);
    }

    if ((myfile == null || !myfile.exists()) && !isCaseSensitive()) {
        myfile = handleNonExistingFile(myfile, currentPath);
    }
    
    return myfile;
}

private File handleExistingFile(File myfile, TokenizedPath currentPath, File canonBase) {
    try {
        String path = getFilePath(myfile, canonBase);
        if (!path.equals(currentPath.toString()) || ON_VMS) {
            myfile = currentPath.findFile(basedir, true);
            if (myfile != null && basedir != null) {
                String currentelement = FILE_UTILS.removeLeadingPath(basedir, myfile);
                if (!currentPath.toString().equals(currentelement)) {
                    // Recreate currentPath with correct case
                }
            }
        }
    } catch (IOException ex) {
        throw new BuildException(ex);
    }
    return myfile;
}

private String getFilePath(File myfile, File canonBase) throws IOException {
    if (basedir == null) {
        return myfile.getCanonicalPath();
    } else {
        return FILE_UTILS.removeLeadingPath(canonBase, myfile.getCanonicalFile());
    }
}

private File handleNonExistingFile(File myfile, TokenizedPath currentPath) {
    File f = currentPath.findFile(basedir, false);
    if (f != null && f.exists()) {
        myfile = f;
    }
    return myfile;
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

private void processExistingFile(File myfile, TokenizedPath currentPath, 
                                String currentelement, Map.Entry entry) {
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

private void processFile(File myfile, TokenizedPath currentPath, 
                        String currentelement, Map.Entry entry) {
    String originalpattern = (String) entry.getValue();
    boolean included = isCaseSensitive()
        ? originalpattern.equals(currentelement)
        : originalpattern.equalsIgnoreCase(currentelement);
    if (included) {
        accountForIncludedFile(currentPath, myfile);
    }
}