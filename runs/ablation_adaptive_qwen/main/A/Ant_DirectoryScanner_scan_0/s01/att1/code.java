public void scan() throws IllegalStateException {
    synchronized (scanLock) {
        if (scanning) {
            handleExistingScan();
            return;
        }
        scanning = true;
    }
    
    File savedBase = basedir;
    try {
        performScanOperation();
    } catch (IOException ex) {
        throw new BuildException(ex);
    } finally {
        basedir = savedBase;
        completeScan();
    }
}

private void handleExistingScan() {
    while (scanning) {
        try {
            scanLock.wait();
        } catch (InterruptedException e) {
            continue;
        }
    }
    if (illegal != null) {
        throw illegal;
    }
}

private void performScanOperation() throws IOException {
    synchronized (this) {
        illegal = null;
        clearResults();
        setupIncludeExcludePatterns();
        
        if (shouldSkipScan()) {
            return;
        }
        
        validateBaseDirectory();
        processRootDirectory();
        checkIncludePatterns();
        clearCaches();
        restoreOriginalPatterns();
    }
}

private void setupIncludeExcludePatterns() {
    boolean nullIncludes = (includes == null);
    includes = nullIncludes ? new String[]{SelectorUtils.DEEP_TREE_MATCH} : includes;
    boolean nullExcludes = (excludes == null);
    excludes = nullExcludes ? new String[0] : excludes;
}

private boolean shouldSkipScan() {
    if (basedir != null && !followSymlinks && SYMLINK_UTILS.isSymbolicLink(basedir)) {
        notFollowedSymlinks.add(basedir.getAbsolutePath());
        basedir = null;
    }
    
    if (basedir == null) {
        return includes == null || includes.length == 0;
    }
    return false;
}

private void validateBaseDirectory() {
    if (basedir != null) {
        if (!basedir.exists()) {
            if (errorOnMissingDir) {
                illegal = new IllegalStateException("basedir " + basedir + DOES_NOT_EXIST_POSTFIX);
            } else {
                return;
            }
        } else if (!basedir.isDirectory()) {
            illegal = new IllegalStateException("basedir " + basedir + " is not a directory.");
        }
        if (illegal != null) {
            throw illegal;
        }
    }
}

private void processRootDirectory() {
    if (isIncluded(TokenizedPath.EMPTY_PATH)) {
        if (!isExcluded(TokenizedPath.EMPTY_PATH)) {
            if (isSelected("", basedir)) {
                dirsIncluded.addElement("");
            } else {
                dirsDeselected.addElement("");
            }
        } else {
            dirsExcluded.addElement("");
        }
    } else {
        dirsNotIncluded.addElement("");
    }
}

private void restoreOriginalPatterns() {
    boolean nullIncludes = (includes == null);
    boolean nullExcludes = (excludes == null);
    includes = nullIncludes ? null : includes;
    excludes = nullExcludes ? null : excludes;
}

private void completeScan() {
    synchronized (scanLock) {
        scanning = false;
        scanLock.notifyAll();
    }
}