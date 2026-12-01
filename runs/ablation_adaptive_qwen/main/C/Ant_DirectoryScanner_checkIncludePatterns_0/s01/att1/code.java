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
    File canonBase = getCanonicalBaseDir();
    Iterator it = newroots.entrySet().iterator();
    
    while (it.hasNext()) {
        Map.Entry entry = (Map.Entry) it.next();
        ScanContext context = createScanContext(entry, canonBase);
        
        if (shouldSkipContext(context)) {
            continue;
        }
        
        processFileOrDirectory(context);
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

private ScanContext createScanContext(Map.Entry entry, File canonBase) {
    ScanContext context = new ScanContext();
    context.currentPath = (TokenizedPath) entry.getKey();
    context.currentelement = context.currentPath.toString();
    context.originalPattern = (String) entry.getValue();
    context.canonBase = canonBase;
    context.myfile = new File(basedir, context.currentelement);
    return context;
}

private boolean shouldSkipContext(ScanContext context) {
    return basedir == null && !FileUtils.isAbsolutePath(context.currentelement);
}

private void processFileOrDirectory(ScanContext context) {
    resolveActualFile(context);
    
    if (!context.myfile.exists() && !isCaseSensitive()) {
        handleCaseInsensitiveNotFound(context);
    }
    
    if (context.myfile.exists()) {
        if (shouldFollowSymlink(context)) {
            if (context.myfile.isDirectory()) {
                processDirectory(context);
            } else {
                processFile(context);
            }
        }
    }
}

private void resolveActualFile(ScanContext context) {
    if (context.myfile.exists()) {
        try {
            String path = getFilePath(context);
            if (!path.equals(context.currentelement) || ON_VMS) {
                resolveCanonicalFile(context);
            }
        } catch (IOException ex) {
            throw new BuildException(ex);
        }
    }
}

private String getFilePath(ScanContext context) {
    return (basedir == null) 
        ? context.myfile.getCanonicalPath()
        : FILE_UTILS.removeLeadingPath(context.canonBase, context.myfile.getCanonicalFile());
}

private void resolveCanonicalFile(ScanContext context) throws IOException {
    File canonicalFile = context.currentPath.findFile(basedir, true);
    if (canonicalFile != null && basedir != null) {
        context.currentelement = FILE_UTILS.removeLeadingPath(basedir, canonicalFile);
        if (!context.currentPath.toString().equals(context.currentelement)) {
            context.currentPath = new TokenizedPath(context.currentelement);
        }
        context.myfile = canonicalFile;
    }
}

private void handleCaseInsensitiveNotFound(ScanContext context) {
    File f = context.currentPath.findFile(basedir, false);
    if (f != null && f.exists()) {
        context.currentelement = (basedir == null)
            ? f.getAbsolutePath()
            : FILE_UTILS.removeLeadingPath(basedir, f);
        context.myfile = f;
        context.currentPath = new TokenizedPath(context.currentelement);
    }
}

private boolean shouldFollowSymlink(ScanContext context) {
    if (!followSymlinks && context.currentPath.isSymlink(basedir)) {
        if (!isExcluded(context.currentPath)) {
            notFollowedSymlinks.add(context.myfile.getAbsolutePath());
        }
        return false;
    }
    return true;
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
        ? context.originalPattern.equals(context.currentelement)
        : context.originalPattern.equalsIgnoreCase(context.currentelement);
        
    if (included) {
        accountForIncludedFile(context.currentPath, context.myfile);
    }
}

private static class ScanContext {
    TokenizedPath currentPath;
    String currentelement;
    String originalPattern;
    File canonBase;
    File myfile;
}