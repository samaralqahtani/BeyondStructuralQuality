private void checkIncludePatterns() {
    ensureNonPatternSetsReady();
    Map newroots = new HashMap();
    
    collectIncludePatterns(newroots);
    
    if (shouldScanEverything(newroots)) {
        scandir(basedir, "", true);
    } else {
        scanSpecificDirectories(newroots);
    }
}

private void collectIncludePatterns(Map newroots) {
    // put in the newroots map the include patterns without wildcard tokens
    for (int i = 0; i < includePatterns.length; i++) {
        String pattern = includePatterns[i].toString();
        if (!shouldSkipPattern(pattern)) {
            newroots.put(includePatterns[i].rtrimWildcardTokens(), pattern);
        }
    }
    
    for (Iterator iter = includeNonPatterns.entrySet().iterator(); iter.hasNext(); ) {
        Map.Entry entry = (Map.Entry) iter.next();
        String pattern = (String) entry.getKey();
        if (!shouldSkipPattern(pattern)) {
            newroots.put((TokenizedPath) entry.getValue(), pattern);
        }
    }
}

private boolean shouldScanEverything(Map newroots) {
    return newroots.containsKey(TokenizedPath.EMPTY_PATH) && basedir != null;
}

private void scanSpecificDirectories(Map newroots) {
    File canonBase = getCanonicalBaseDir();
    
    Iterator it = newroots.entrySet().iterator();
    while (it.hasNext()) {
        Map.Entry entry = (Map.Entry) it.next();
        TokenizedPath currentPath = (TokenizedPath) entry.getKey();
        String currentelement = currentPath.toString();
        
        if (basedir == null && !FileUtils.isAbsolutePath(currentelement)) {
            continue;
        }
        
        File myfile = new File(basedir, currentelement);
        myfile = resolveActualFile(myfile, currentPath, currentelement, canonBase);
        
        if (myfile != null && myfile.exists()) {
            if (handleSymlink(myfile, currentPath)) {
                continue;
            }
            
            if (myfile.isDirectory()) {
                handleDirectory(myfile, currentPath, currentelement);
            } else {
                String originalpattern = (String) entry.getValue();
                handleFile(myfile, currentPath, originalpattern, currentelement);
            }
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

private File resolveActualFile(File myfile, TokenizedPath currentPath, 
                               String currentelement, File canonBase) {
    if (myfile.exists()) {
        // may be on a case insensitive file system. We want
        // the results to show what's really on the disk, so
        // we need to double check.
        try {
            String path = (basedir == null)
                ? myfile.getCanonicalPath()
                : FILE_UTILS.removeLeadingPath(canonBase, myfile.getCanonicalFile());
                
            if (!path.equals(currentelement) || ON_VMS) {
                myfile = currentPath.findFile(basedir, true);
                if (myfile != null && basedir != null) {
                    currentelement = FILE_UTILS.removeLeadingPath(basedir, myfile);
                    if (!currentPath.toString().equals(currentelement)) {
                        // Note: This doesn't modify the loop variable, so it's limited impact
                    }
                }
            }
        } catch (IOException ex) {
            throw new BuildException(ex);
        }
    }

    if ((myfile == null || !myfile.exists()) && !isCaseSensitive()) {
        File f = currentPath.findFile(basedir, false);
        if (f != null && f.exists()) {
            // adapt currentelement to the case we've actually found
            currentelement = (basedir == null)
                ? f.getAbsolutePath()
                : FILE_UTILS.removeLeadingPath(basedir, f);
            myfile = f;
        }
    }
    
    return myfile;
}

private boolean handleSymlink(File myfile, TokenizedPath currentPath) {
    if (!followSymlinks && currentPath.isSymlink(basedir)) {
        if (!isExcluded(currentPath)) {
            notFollowedSymlinks.add(myfile.getAbsolutePath());
        }
        return true;
    }
    return false;
}

private void handleDirectory(File myfile, TokenizedPath currentPath, String currentelement) {
    if (isIncluded(currentPath) && currentelement.length() > 0) {
        accountForIncludedDir(currentPath, myfile, true);
    } else {
        scandir(myfile, currentPath, true);
    }
}

private void handleFile(File myfile, TokenizedPath currentPath, 
                       String originalpattern, String currentelement) {
    boolean included = isCaseSensitive()
        ? originalpattern.equals(currentelement)
        : originalpattern.equalsIgnoreCase(currentelement);
        
    if (included) {
        accountForIncludedFile(currentPath, myfile);
    }
}