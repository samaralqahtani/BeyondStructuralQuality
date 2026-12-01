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

    // put in the newroots map the include patterns without wildcard tokens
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

private void scanSelectedDirectories(Map newroots) {
    File canonBase = getCanonicalBaseDir();
    
    Iterator it = newroots.entrySet().iterator();
    while (it.hasNext()) {
        Map.Entry entry = (Map.Entry) it.next();
        ScanEntry scanEntry = createScanEntry(entry, canonBase);
        
        if (shouldSkipFile(scanEntry)) {
            continue;
        }
        
        resolveActualFile(scanEntry, canonBase);
        
        if (scanEntry.myfile != null && scanEntry.myfile.exists()) {
            processExistingFile(scanEntry);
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

private ScanEntry createScanEntry(Map.Entry entry, File canonBase) {
    ScanEntry scanEntry = new ScanEntry();
    scanEntry.currentPath = (TokenizedPath) entry.getKey();
    scanEntry.currentelement = scanEntry.currentPath.toString();
    scanEntry.originalpattern = (String) entry.getValue();
    scanEntry.myfile = new File(basedir, scanEntry.currentelement);
    return scanEntry;
}

private boolean shouldSkipFile(ScanEntry scanEntry) {
    return basedir == null && !FileUtils.isAbsolutePath(scanEntry.currentelement);
}

private void resolveActualFile(ScanEntry scanEntry, File canonBase) {
    if (scanEntry.myfile.exists()) {
        updateFilePathIfNecessary(scanEntry, canonBase);
    }
    
    if ((scanEntry.myfile == null || !scanEntry.myfile.exists()) && !isCaseSensitive()) {
        handleCaseInsensitiveNotFound(scanEntry);
    }
}

private void updateFilePathIfNecessary(ScanEntry scanEntry, File canonBase) {
    try {
        String path = (basedir == null)
            ? scanEntry.myfile.getCanonicalPath()
            : FILE_UTILS.removeLeadingPath(canonBase, scanEntry.myfile.getCanonicalFile());
            
        if (!path.equals(scanEntry.currentelement) || ON_VMS) {
            File f = scanEntry.currentPath.findFile(basedir, true);
            if (f != null && basedir != null) {
                scanEntry.currentelement = FILE_UTILS.removeLeadingPath(basedir, f);
                if (!scanEntry.currentPath.toString().equals(scanEntry.currentelement)) {
                    scanEntry.currentPath = new TokenizedPath(scanEntry.currentelement);
                }
            }
            scanEntry.myfile = f;
        }
    } catch (IOException ex) {
        throw new BuildException(ex);
    }
}

private void handleCaseInsensitiveNotFound(ScanEntry scanEntry) {
    File f = scanEntry.currentPath.findFile(basedir, false);
    if (f != null && f.exists()) {
        // adapt currentelement to the case we've actually found
        scanEntry.currentelement = (basedir == null)
            ? f.getAbsolutePath()
            : FILE_UTILS.removeLeadingPath(basedir, f);
        scanEntry.myfile = f;
        scanEntry.currentPath = new TokenizedPath(scanEntry.currentelement);
    }
}

private void processExistingFile(ScanEntry scanEntry) {
    if (!followSymlinks && scanEntry.currentPath.isSymlink(basedir)) {
        handleSymlink(scanEntry);
        return;
    }
    
    if (scanEntry.myfile.isDirectory()) {
        processDirectory(scanEntry);
    } else {
        processFile(scanEntry);
    }
}

private void handleSymlink(ScanEntry scanEntry) {
    if (!isExcluded(scanEntry.currentPath)) {
        notFollowedSymlinks.add(scanEntry.myfile.getAbsolutePath());
    }
}

private void processDirectory(ScanEntry scanEntry) {
    if (isIncluded(scanEntry.currentPath) && scanEntry.currentelement.length() > 0) {
        accountForIncludedDir(scanEntry.currentPath, scanEntry.myfile, true);
    } else {
        scandir(scanEntry.myfile, scanEntry.currentPath, true);
    }
}

private void processFile(ScanEntry scanEntry) {
    boolean included = isCaseSensitive()
        ? scanEntry.originalpattern.equals(scanEntry.currentelement)
        : scanEntry.originalpattern.equalsIgnoreCase(scanEntry.currentelement);
        
    if (included) {
        accountForIncludedFile(scanEntry.currentPath, scanEntry.myfile);
    }
}

private static class ScanEntry {
    TokenizedPath currentPath;
    String currentelement;
    String originalpattern;
    File myfile;
}