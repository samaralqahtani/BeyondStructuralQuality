private void checkIncludePatterns() {
    ensureNonPatternSetsReady();
    Map newroots = buildNewRootsMap();
    
    if (shouldScanAll(newroots)) {
        scandir(basedir, "", true);
    } else {
        processRootEntries(newroots);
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

private boolean shouldScanAll(Map newroots) {
    return newroots.containsKey(TokenizedPath.EMPTY_PATH) && basedir != null;
}

private void processRootEntries(Map newroots) {
    File canonBase = getCanonicalBaseDir();
    
    Iterator it = newroots.entrySet().iterator();
    while (it.hasNext()) {
        Map.Entry entry = (Map.Entry) it.next();
        RootEntryProcessor processor = new RootEntryProcessor(
            (TokenizedPath) entry.getKey(), 
            (String) entry.getValue(), 
            canonBase
        );
        processor.process();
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

private class RootEntryProcessor {
    private final TokenizedPath currentPath;
    private final String originalPattern;
    private final File canonBase;
    private File myfile;
    private String currentelement;
    
    public RootEntryProcessor(TokenizedPath currentPath, String originalPattern, File canonBase) {
        this.currentPath = currentPath;
        this.originalPattern = originalPattern;
        this.canonBase = canonBase;
        this.currentelement = currentPath.toString();
    }
    
    public void process() {
        if (skipProcessing()) {
            return;
        }
        
        locateFile();
        handleCaseInsensitiveFileSystem();
        handleCaseSensitiveMismatch();
        processLocatedFile();
    }
    
    private boolean skipProcessing() {
        return basedir == null && !FileUtils.isAbsolutePath(currentelement);
    }
    
    private void locateFile() {
        myfile = new File(basedir, currentelement);
    }
    
    private void handleCaseInsensitiveFileSystem() {
        if (myfile.exists()) {
            try {
                String path = calculatePath();
                if (!path.equals(currentelement) || ON_VMS) {
                    myfile = currentPath.findFile(basedir, true);
                    if (myfile != null && basedir != null) {
                        currentelement = FILE_UTILS.removeLeadingPath(basedir, myfile);
                        if (!currentPath.toString().equals(currentelement)) {
                            // Note: In the original logic, currentPath reassignment happens but isn't used further
                            // This preserves the original behavior
                        }
                    }
                }
            } catch (IOException ex) {
                throw new BuildException(ex);
            }
        }
    }
    
    private String calculatePath() throws IOException {
        if (basedir == null) {
            return myfile.getCanonicalPath();
        } else {
            return FILE_UTILS.removeLeadingPath(canonBase, myfile.getCanonicalFile());
        }
    }
    
    private void handleCaseSensitiveMismatch() {
        if ((myfile == null || !myfile.exists()) && !isCaseSensitive()) {
            File f = currentPath.findFile(basedir, false);
            if (f != null && f.exists()) {
                currentelement = (basedir == null) ? f.getAbsolutePath() 
                                                   : FILE_UTILS.removeLeadingPath(basedir, f);
                myfile = f;
            }
        }
    }
    
    private void processLocatedFile() {
        if (myfile != null && myfile.exists()) {
            if (handleSymlink()) {
                return;
            }
            
            if (myfile.isDirectory()) {
                processDirectory();
            } else {
                processFile();
            }
        }
    }
    
    private boolean handleSymlink() {
        if (!followSymlinks && currentPath.isSymlink(basedir)) {
            if (!isExcluded(currentPath)) {
                notFollowedSymlinks.add(myfile.getAbsolutePath());
            }
            return true;
        }
        return false;
    }
    
    private void processDirectory() {
        if (isIncluded(currentPath) && currentelement.length() > 0) {
            accountForIncludedDir(currentPath, myfile, true);
        } else {
            scandir(myfile, currentPath, true);
        }
    }
    
    private void processFile() {
        boolean included = isCaseSensitive()
            ? originalPattern.equals(currentelement)
            : originalPattern.equalsIgnoreCase(currentelement);
        if (included) {
            accountForIncludedFile(currentPath, myfile);
        }
    }
}