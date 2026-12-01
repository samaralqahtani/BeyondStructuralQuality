private void checkIncludePatterns() {
    ensureNonPatternSetsReady();
    Map newroots = buildNewRootsMap();
    
    if (shouldScanEverything(newroots)) {
        scandir(basedir, "", true);
    } else {
        scanSpecificDirectories(newroots);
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

private void scanSpecificDirectories(Map newroots) {
    File canonBase = getCanonicalBaseDir();
    
    Iterator it = newroots.entrySet().iterator();
    while (it.hasNext()) {
        Map.Entry entry = (Map.Entry) it.next();
        ScanEntry scanEntry = new ScanEntry(entry, canonBase);
        
        if (shouldSkipEntry(scanEntry)) {
            continue;
        }
        
        processScanEntry(scanEntry);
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

private boolean shouldSkipEntry(ScanEntry scanEntry) {
    return basedir == null && !FileUtils.isAbsolutePath(scanEntry.currentElement);
}

private void processScanEntry(ScanEntry scanEntry) {
    File myfile = resolveFile(scanEntry);
    
    if (myfile != null && myfile.exists()) {
        handleExistingFile(scanEntry, myfile);
    }
}

private File resolveFile(ScanEntry scanEntry) {
    File myfile = new File(basedir, scanEntry.currentElement);
    
    if (myfile.exists()) {
        myfile = adjustForCaseSensitivity(scanEntry, myfile);
    }
    
    if ((myfile == null || !myfile.exists()) && !isCaseSensitive()) {
        myfile = findCaseInsensitiveMatch(scanEntry);
    }
    
    return myfile;
}

private File adjustForCaseSensitivity(ScanEntry scanEntry, File myfile) {
    try {
        String path = getCurrentPath(scanEntry, myfile);
        if (!path.equals(scanEntry.currentElement) || ON_VMS) {
            myfile = scanEntry.currentPath.findFile(basedir, true);
            if (myfile != null && basedir != null) {
                updateScanEntryForFoundFile(scanEntry, myfile);
            }
        }
    } catch (IOException ex) {
        throw new BuildException(ex);
    }
    return myfile;
}

private String getCurrentPath(ScanEntry scanEntry, File myfile) throws IOException {
    return (basedir == null) 
        ? myfile.getCanonicalPath()
        : FILE_UTILS.removeLeadingPath(scanEntry.canonBase, myfile.getCanonicalFile());
}

private void updateScanEntryForFoundFile(ScanEntry scanEntry, File myfile) {
    String newPath = FILE_UTILS.removeLeadingPath(basedir, myfile);
    if (!scanEntry.currentPath.toString().equals(newPath)) {
        scanEntry.currentPath = new TokenizedPath(newPath);
        scanEntry.currentElement = newPath;
    }
}

private File findCaseInsensitiveMatch(ScanEntry scanEntry) {
    File f = scanEntry.currentPath.findFile(basedir, false);
    if (f != null && f.exists()) {
        scanEntry.currentElement = (basedir == null)
            ? f.getAbsolutePath()
            : FILE_UTILS.removeLeadingPath(basedir, f);
        return f;
    }
    return null;
}

private void handleExistingFile(ScanEntry scanEntry, File myfile) {
    if (!followSymlinks && scanEntry.currentPath.isSymlink(basedir)) {
        handleSymlink(scanEntry, myfile);
        return;
    }
    
    if (myfile.isDirectory()) {
        handleDirectory(scanEntry, myfile);
    } else {
        handleFile(scanEntry, myfile);
    }
}

private void handleSymlink(ScanEntry scanEntry, File myfile) {
    if (!isExcluded(scanEntry.currentPath)) {
        notFollowedSymlinks.add(myfile.getAbsolutePath());
    }
}

private void handleDirectory(ScanEntry scanEntry, File myfile) {
    if (isIncluded(scanEntry.currentPath) && scanEntry.currentElement.length() > 0) {
        accountForIncludedDir(scanEntry.currentPath, myfile, true);
    } else {
        scandir(myfile, scanEntry.currentPath, true);
    }
}

private void handleFile(ScanEntry scanEntry, File myfile) {
    String originalPattern = (String) scanEntry.entry.getValue();
    boolean included = isCaseSensitive()
        ? originalPattern.equals(scanEntry.currentElement)
        : originalPattern.equalsIgnoreCase(scanEntry.currentElement);
        
    if (included) {
        accountForIncludedFile(scanEntry.currentPath, myfile);
    }
}

private static class ScanEntry {
    Map.Entry entry;
    TokenizedPath currentPath;
    String currentElement;
    File canonBase;
    
    ScanEntry(Map.Entry entry, File canonBase) {
        this.entry = entry;
        this.currentPath = (TokenizedPath) entry.getKey();
        this.currentElement = this.currentPath.toString();
        this.canonBase = canonBase;
    }
}