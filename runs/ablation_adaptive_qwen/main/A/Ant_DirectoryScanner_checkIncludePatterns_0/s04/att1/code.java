private void checkIncludePatterns() {
    ensureNonPatternSetsReady();
    Map newroots = collectIncludePatterns();
    
    if (shouldScanEverything(newroots)) {
        scandir(basedir, "", true);
    } else {
        scanSpecificDirectories(newroots);
    }
}

private Map collectIncludePatterns() {
    Map newroots = new HashMap();
    
    // Process include patterns
    for (int i = 0; i < includePatterns.length; i++) {
        String pattern = includePatterns[i].toString();
        if (!shouldSkipPattern(pattern)) {
            newroots.put(includePatterns[i].rtrimWildcardTokens(), pattern);
        }
    }
    
    // Process non-patterns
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

private void scanSpecificDirectories(Map newroots) {
    File canonBase = getCanonicalBaseDirectory();
    
    for (Iterator iter = newroots.entrySet().iterator(); iter.hasNext(); ) {
        Map.Entry entry = (Map.Entry) iter.next();
        ScanContext context = createScanContext(entry, canonBase);
        
        if (shouldSkipPath(context)) {
            continue;
        }
        
        validateAndNormalizeFile(context);
        handleCaseInsensitiveMatch(context);
        
        if (context.myfile != null && context.myfile.exists()) {
            if (shouldSkipSymlink(context)) {
                continue;
            }
            
            processExistingFile(context);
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

private ScanContext createScanContext(Map.Entry entry, File canonBase) {
    ScanContext context = new ScanContext();
    context.entry = entry;
    context.currentPath = (TokenizedPath) entry.getKey();
    context.currentelement = context.currentPath.toString();
    context.canonBase = canonBase;
    context.originalpattern = (String) entry.getValue();
    return context;
}

private boolean shouldSkipPath(ScanContext context) {
    return basedir == null && !FileUtils.isAbsolutePath(context.currentelement);
}

private void validateAndNormalizeFile(ScanContext context) {
    context.myfile = new File(basedir, context.currentelement);
    
    if (context.myfile.exists()) {
        normalizeFilePath(context);
    }
}

private void normalizeFilePath(ScanContext context) {
    try {
        String path = (basedir == null)
            ? context.myfile.getCanonicalPath()
            : FILE_UTILS.removeLeadingPath(context.canonBase,
                         context.myfile.getCanonicalFile());
                         
        if (!path.equals(context.currentelement) || ON_VMS) {
            File normalizedFile = context.currentPath.findFile(basedir, true);
            if (normalizedFile != null && basedir != null) {
                updateContextWithNormalizedPath(context, normalizedFile);
            }
        }
    } catch (IOException ex) {
        throw new BuildException(ex);
    }
}

private void updateContextWithNormalizedPath(ScanContext context, File normalizedFile) {
    String normalizedPath = (basedir == null)
        ? normalizedFile.getAbsolutePath()
        : FILE_UTILS.removeLeadingPath(basedir, normalizedFile);
        
    if (!context.currentPath.toString().equals(normalizedPath)) {
        context.currentelement = normalizedPath;
        context.currentPath = new TokenizedPath(normalizedPath);
    }
    context.myfile = normalizedFile;
}

private void handleCaseInsensitiveMatch(ScanContext context) {
    if ((context.myfile == null || !context.myfile.exists()) && !isCaseSensitive()) {
        File caseInsensitiveFile = context.currentPath.findFile(basedir, false);
        if (caseInsensitiveFile != null && caseInsensitiveFile.exists()) {
            updateContextForCaseInsensitiveMatch(context, caseInsensitiveFile);
        }
    }
}

private void updateContextForCaseInsensitiveMatch(ScanContext context, File file) {
    context.currentelement = (basedir == null)
        ? file.getAbsolutePath()
        : FILE_UTILS.removeLeadingPath(basedir, file);
    context.myfile = file;
    context.currentPath = new TokenizedPath(context.currentelement);
}

private boolean shouldSkipSymlink(ScanContext context) {
    if (followSymlinks || !context.currentPath.isSymlink(basedir)) {
        return false;
    }
    
    if (!isExcluded(context.currentPath)) {
        notFollowedSymlinks.add(context.myfile.getAbsolutePath());
    }
    return true;
}

private void processExistingFile(ScanContext context) {
    if (context.myfile.isDirectory()) {
        processDirectory(context);
    } else {
        processFile(context);
    }
}

private void processDirectory(ScanContext context) {
    if (isIncluded(context.currentPath) && context.currentelement.length() > 0) {
        accountForIncludedDir(context.currentPath, context.myfile, true);
    } else {
        scandir(context.myfile, context.currentPath, true);
    }
}

private void processFile(ScanContext context) {
    boolean included = isCaseSensitive()
        ? context.originalpattern.equals(context.currentelement)
        : context.originalpattern.equalsIgnoreCase(context.currentelement);
        
    if (included) {
        accountForIncludedFile(context.currentPath, context.myfile);
    }
}

private static class ScanContext {
    Map.Entry entry;
    TokenizedPath currentPath;
    String currentelement;
    File canonBase;
    String originalpattern;
    File myfile;
}