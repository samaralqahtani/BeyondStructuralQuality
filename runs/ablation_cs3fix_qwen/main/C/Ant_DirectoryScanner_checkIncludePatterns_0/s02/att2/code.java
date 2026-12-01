private void checkIncludePatterns() {
    ensureNonPatternSetsReady();
    Map newroots = collectNewRoots();
    
    if (shouldScanEverything(newroots)) {
        scandir(basedir, "", true);
    } else {
        processRootEntries(newroots);
    }
}

private Map collectNewRoots() {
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

private void processRootEntries(Map newroots) {
    Iterator it = newroots.entrySet().iterator();
    File canonBase = getCanonicalBase();
    
    while (it.hasNext()) {
        Map.Entry entry = (Map.Entry) it.next();
        TokenizedPath currentPath = (TokenizedPath) entry.getKey();
        String currentelement = currentPath.toString();
        
        if (shouldSkipEntry(currentelement)) {
            continue;
        }
        
        File myfile = new File(basedir, currentelement);
        myfile = resolveFile(currentPath, currentelement, myfile, canonBase);
        
        if (myfile != null && myfile.exists()) {
            if (shouldSkipSymlink(currentPath, myfile)) {
                continue;
            }
            
            processExistingFile(currentPath, myfile, entry, currentelement);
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

private boolean shouldSkipEntry(String currentelement) {
    return basedir == null && !FileUtils.isAbsolutePath(currentelement);
}

private File resolveFile(TokenizedPath currentPath, String currentelement, 
                         File myfile, File canonBase) {
    if (myfile.exists()) {
        // may be on a case insensitive file system.  We want
        // the results to show what's really on the disk, so
        // we need to double check.
        try {
            String path = (basedir == null)
                ? myfile.getCanonicalPath()
                : FILE_UTILS.removeLeadingPath(canonBase, myfile.getCanonicalFile());
                
            if (!path.equals(currentelement) || ON_VMS) {
                myfile = currentPath.findFile(basedir, true);
                if (myfile != null && basedir != null) {
                    String adjustedPath = FILE_UTILS.removeLeadingPath(basedir, myfile);
                    if (!currentPath.toString().equals(adjustedPath)) {
                        // We don't update currentPath here as it's not used after this point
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
            myfile = f;
        }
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

private void processExistingFile(TokenizedPath currentPath, File myfile, 
                                 Map.Entry entry, String currentelement) {
    if (myfile.isDirectory()) {
        processDirectory(currentPath, myfile, currentelement);
    } else {
        processFile(currentPath, myfile, entry, currentelement);
    }
}

private void processDirectory(TokenizedPath currentPath, File myfile, String currentelement) {
    if (isIncluded(currentPath) && currentelement.length() > 0) {
        accountForIncludedDir(currentPath, myfile, true);
    } else {
        scandir(myfile, currentPath, true);
    }
}

private void processFile(TokenizedPath currentPath, File myfile, 
                         Map.Entry entry, String currentelement) {
    String originalpattern = (String) entry.getValue();
    boolean included = isCaseSensitive()
        ? originalpattern.equals(currentelement)
        : originalpattern.equalsIgnoreCase(currentelement);
        
    if (included) {
        accountForIncludedFile(currentPath, myfile);
    }
}