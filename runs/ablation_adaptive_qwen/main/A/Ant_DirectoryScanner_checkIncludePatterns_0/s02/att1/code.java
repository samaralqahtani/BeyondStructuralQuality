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
    File canonBase = getCanonicalBase();
    
    for (Iterator it = newroots.entrySet().iterator(); it.hasNext(); ) {
        Map.Entry entry = (Map.Entry) it.next();
        PatternProcessingContext context = createProcessingContext(entry, canonBase);
        
        if (shouldSkipProcessing(context)) {
            continue;
        }
        
        validateAndNormalizeFile(context);
        handleFileProcessing(context);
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

private class PatternProcessingContext {
    TokenizedPath currentPath;
    String currentElement;
    String originalPattern;
    File file;
    File canonicalBase;
    
    PatternProcessingContext(TokenizedPath path, String element, String pattern, 
                           File file, File canonicalBase) {
        this.currentPath = path;
        this.currentElement = element;
        this.originalPattern = pattern;
        this.file = file;
        this.canonicalBase = canonicalBase;
    }
}

private PatternProcessingContext createProcessingContext(Map.Entry entry, File canonBase) {
    TokenizedPath currentPath = (TokenizedPath) entry.getKey();
    String currentElement = currentPath.toString();
    String originalPattern = (String) entry.getValue();
    File file = new File(basedir, currentElement);
    
    return new PatternProcessingContext(currentPath, currentElement, originalPattern, file, canonBase);
}

private boolean shouldSkipProcessing(PatternProcessingContext context) {
    return basedir == null && !FileUtils.isAbsolutePath(context.currentElement);
}

private void validateAndNormalizeFile(PatternProcessingContext context) {
    if (context.file.exists()) {
        normalizeFilePath(context);
    }
    
    if ((context.file == null || !context.file.exists()) && !isCaseSensitive()) {
        handleCaseInsensitiveFallback(context);
    }
}

private void normalizeFilePath(PatternProcessingContext context) {
    try {
        String path = (basedir == null)
            ? context.file.getCanonicalPath()
            : FILE_UTILS.removeLeadingPath(context.canonicalBase,
                         context.file.getCanonicalFile());
                         
        if (!path.equals(context.currentElement) || ON_VMS) {
            File normalizedFile = context.currentPath.findFile(basedir, true);
            if (normalizedFile != null && basedir != null) {
                updateContextWithNormalizedFile(context, normalizedFile);
            }
        }
    } catch (IOException ex) {
        throw new BuildException(ex);
    }
}

private void updateContextWithNormalizedFile(PatternProcessingContext context, File normalizedFile) {
    String normalizedPath = FILE_UTILS.removeLeadingPath(basedir, normalizedFile);
    if (!context.currentPath.toString().equals(normalizedPath)) {
        context.currentPath = new TokenizedPath(normalizedPath);
    }
    context.file = normalizedFile;
    context.currentElement = normalizedPath;
}

private void handleCaseInsensitiveFallback(PatternProcessingContext context) {
    File foundFile = context.currentPath.findFile(basedir, false);
    if (foundFile != null && foundFile.exists()) {
        context.currentElement = (basedir == null)
            ? foundFile.getAbsolutePath()
            : FILE_UTILS.removeLeadingPath(basedir, foundFile);
        context.file = foundFile;
        context.currentPath = new TokenizedPath(context.currentElement);
    }
}

private void handleFileProcessing(PatternProcessingContext context) {
    if (context.file != null && context.file.exists()) {
        if (shouldHandleSymlink(context)) {
            handleSymlink(context);
            return;
        }
        
        if (context.file.isDirectory()) {
            handleDirectory(context);
        } else {
            handleFile(context);
        }
    }
}

private boolean shouldHandleSymlink(PatternProcessingContext context) {
    return !followSymlinks && context.currentPath.isSymlink(basedir);
}

private void handleSymlink(PatternProcessingContext context) {
    if (!isExcluded(context.currentPath)) {
        notFollowedSymlinks.add(context.file.getAbsolutePath());
    }
}

private void handleDirectory(PatternProcessingContext context) {
    if (isIncluded(context.currentPath) && context.currentElement.length() > 0) {
        accountForIncludedDir(context.currentPath, context.file, true);
    } else {
        scandir(context.file, context.currentPath, true);
    }
}

private void handleFile(PatternProcessingContext context) {
    boolean included = isCaseSensitive()
        ? context.originalPattern.equals(context.currentElement)
        : context.originalPattern.equalsIgnoreCase(context.currentElement);
        
    if (included) {
        accountForIncludedFile(context.currentPath, context.file);
    }
}