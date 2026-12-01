private void checkIncludePatterns() {
    ensureNonPatternSetsReady();
    Map newroots = buildNewRootsMap();
    
    if (shouldScanEverything(newroots)) {
        scandir(basedir, "", true);
    } else {
        processIncludePatterns(newroots);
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

private void processIncludePatterns(Map newroots) {
    File canonBase = getCanonicalBaseDirectory();
    
    Iterator it = newroots.entrySet().iterator();
    while (it.hasNext()) {
        Map.Entry entry = (Map.Entry) it.next();
        PatternProcessingContext context = createProcessingContext(entry, canonBase);
        
        validateAndAdjustFile(context);
        handleCaseInsensitiveMatch(context);
        processValidFile(context);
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

private PatternProcessingContext createProcessingContext(Map.Entry entry, File canonBase) {
    TokenizedPath currentPath = (TokenizedPath) entry.getKey();
    String currentelement = currentPath.toString();
    
    return new PatternProcessingContext(currentPath, currentelement, 
                                       (String) entry.getValue(), canonBase);
}

private void validateAndAdjustFile(PatternProcessingContext context) {
    if (basedir == null && !FileUtils.isAbsolutePath(context.currentelement)) {
        context.myfile = null;
        return;
    }
    
    context.myfile = new File(basedir, context.currentelement);
    
    if (context.myfile.exists()) {
        adjustForCanonicalPath(context);
    }
}

private void adjustForCanonicalPath(PatternProcessingContext context) {
    try {
        String path = (basedir == null)
            ? context.myfile.getCanonicalPath()
            : FILE_UTILS.removeLeadingPath(context.canonBase, 
                         context.myfile.getCanonicalFile());
                         
        if (!path.equals(context.currentelement) || ON_VMS) {
            context.myfile = context.currentPath.findFile(basedir, true);
            if (context.myfile != null && basedir != null) {
                updateCurrentElement(context);
            }
        }
    } catch (IOException ex) {
        throw new BuildException(ex);
    }
}

private void updateCurrentElement(PatternProcessingContext context) {
    context.currentelement = FILE_UTILS.removeLeadingPath(basedir, context.myfile);
    if (!context.currentPath.toString().equals(context.currentelement)) {
        context.currentPath = new TokenizedPath(context.currentelement);
    }
}

private void handleCaseInsensitiveMatch(PatternProcessingContext context) {
    if ((context.myfile == null || !context.myfile.exists()) && !isCaseSensitive()) {
        File f = context.currentPath.findFile(basedir, false);
        if (f != null && f.exists()) {
            updateContextForFoundFile(context, f);
        }
    }
}

private void updateContextForFoundFile(PatternProcessingContext context, File f) {
    context.currentelement = (basedir == null)
        ? f.getAbsolutePath()
        : FILE_UTILS.removeLeadingPath(basedir, f);
    context.myfile = f;
    context.currentPath = new TokenizedPath(context.currentelement);
}

private void processValidFile(PatternProcessingContext context) {
    if (context.myfile == null || !context.myfile.exists()) {
        return;
    }
    
    if (shouldHandleSymlink(context)) {
        handleSymlink(context);
        return;
    }
    
    if (context.myfile.isDirectory()) {
        processDirectory(context);
    } else {
        processFile(context);
    }
}

private boolean shouldHandleSymlink(PatternProcessingContext context) {
    return !followSymlinks && context.currentPath.isSymlink(basedir);
}

private void handleSymlink(PatternProcessingContext context) {
    if (!isExcluded(context.currentPath)) {
        notFollowedSymlinks.add(context.myfile.getAbsolutePath());
    }
}

private void processDirectory(PatternProcessingContext context) {
    if (isIncluded(context.currentPath) && context.currentelement.length() > 0) {
        accountForIncludedDir(context.currentPath, context.myfile, true);
    } else {
        scandir(context.myfile, context.currentPath, true);
    }
}

private void processFile(PatternProcessingContext context) {
    boolean included = isCaseSensitive()
        ? context.originalpattern.equals(context.currentelement)
        : context.originalpattern.equalsIgnoreCase(context.currentelement);
        
    if (included) {
        accountForIncludedFile(context.currentPath, context.myfile);
    }
}

private static class PatternProcessingContext {
    TokenizedPath currentPath;
    String currentelement;
    String originalpattern;
    File canonBase;
    File myfile;
    
    PatternProcessingContext(TokenizedPath currentPath, String currentelement, 
                           String originalpattern, File canonBase) {
        this.currentPath = currentPath;
        this.currentelement = currentelement;
        this.originalpattern = originalpattern;
        this.canonBase = canonBase;
        this.myfile = null;
    }
}