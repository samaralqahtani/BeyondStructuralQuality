private void checkIncludePatterns() {
    ensureNonPatternSetsReady();
    Map newroots = collectNewRoots();
    
    if (shouldScanEverything(newroots)) {
        scandir(basedir, "", true);
    } else {
        processRoots(newroots);
    }
}

private Map collectNewRoots() {
    Map newroots = new HashMap();
    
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
        ProcessRootResult result = processRootEntry(entry, canonBase);
        
        if (result.shouldContinue) {
            handleFileOrDirectory(result);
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

private ProcessRootResult processRootEntry(Map.Entry entry, File canonBase) {
    TokenizedPath currentPath = (TokenizedPath) entry.getKey();
    String currentelement = currentPath.toString();
    
    if (basedir == null && !FileUtils.isAbsolutePath(currentelement)) {
        return new ProcessRootResult(false, null, null, null, currentPath, currentelement);
    }
    
    File myfile = new File(basedir, currentelement);
    myfile = resolveActualFile(myfile, currentPath, currentelement, canonBase);
    
    if (myfile == null || !myfile.exists()) {
        ResolutionResult resolved = handleNonExistentFile(currentPath, currentelement);
        myfile = resolved.myfile;
        currentPath = resolved.currentPath;
        currentelement = resolved.currentelement;
    }
    
    return new ProcessRootResult(true, myfile, entry, currentelement, currentPath, currentelement);
}

private File resolveActualFile(File myfile, TokenizedPath currentPath, String currentelement, File canonBase) {
    if (myfile.exists()) {
        try {
            String path = (basedir == null)
                ? myfile.getCanonicalPath()
                : FILE_UTILS.removeLeadingPath(canonBase, myfile.getCanonicalFile());
                
            if (!path.equals(currentelement) || ON_VMS) {
                myfile = currentPath.findFile(basedir, true);
                if (myfile != null && basedir != null) {
                    String adjustedElement = FILE_UTILS.removeLeadingPath(basedir, myfile);
                    if (!currentPath.toString().equals(adjustedElement)) {
                        // Return the file as-is, path adjustment handled elsewhere
                    }
                }
            }
        } catch (IOException ex) {
            throw new BuildException(ex);
        }
    }
    return myfile;
}

private ResolutionResult handleNonExistentFile(TokenizedPath currentPath, String currentelement) {
    File myfile = null;
    if (!isCaseSensitive()) {
        File f = currentPath.findFile(basedir, false);
        if (f != null && f.exists()) {
            currentelement = (basedir == null)
                ? f.getAbsolutePath()
                : FILE_UTILS.removeLeadingPath(basedir, f);
            myfile = f;
            currentPath = new TokenizedPath(currentelement);
        }
    }
    return new ResolutionResult(myfile, currentPath, currentelement);
}

private void handleFileOrDirectory(ProcessRootResult result) {
    File myfile = result.myfile;
    Map.Entry entry = result.entry;
    String currentelement = result.currentelement;
    TokenizedPath currentPath = result.currentPath;
    
    if (myfile != null && myfile.exists()) {
        if (!followSymlinks && currentPath.isSymlink(basedir)) {
            handleSymlink(myfile, currentPath);
            return;
        }
        
        if (myfile.isDirectory()) {
            handleDirectory(currentPath, myfile, currentelement);
        } else {
            handleFile(entry, currentPath, myfile, currentelement);
        }
    }
}

private void handleSymlink(File myfile, TokenizedPath currentPath) {
    if (!isExcluded(currentPath)) {
        notFollowedSymlinks.add(myfile.getAbsolutePath());
    }
}

private void handleDirectory(TokenizedPath currentPath, File myfile, String currentelement) {
    if (isIncluded(currentPath) && currentelement.length() > 0) {
        accountForIncludedDir(currentPath, myfile, true);
    } else {
        scandir(myfile, currentPath, true);
    }
}

private void handleFile(Map.Entry entry, TokenizedPath currentPath, File myfile, String currentelement) {
    String originalpattern = (String) entry.getValue();
    boolean included = isCaseSensitive()
        ? originalpattern.equals(currentelement)
        : originalpattern.equalsIgnoreCase(currentelement);
        
    if (included) {
        accountForIncludedFile(currentPath, myfile);
    }
}

private static class ProcessRootResult {
    final boolean shouldContinue;
    final File myfile;
    final Map.Entry entry;
    final String currentelement;
    final TokenizedPath currentPath;
    final String originalElement;
    
    ProcessRootResult(boolean shouldContinue, File myfile, Map.Entry entry, 
                     String currentelement, TokenizedPath currentPath, String originalElement) {
        this.shouldContinue = shouldContinue;
        this.myfile = myfile;
        this.entry = entry;
        this.currentelement = currentelement;
        this.currentPath = currentPath;
        this.originalElement = originalElement;
    }
}

private static class ResolutionResult {
    final File myfile;
    final TokenizedPath currentPath;
    final String currentelement;
    
    ResolutionResult(File myfile, TokenizedPath currentPath, String currentelement) {
        this.myfile = myfile;
        this.currentPath = currentPath;
        this.currentelement = currentelement;
    }
}