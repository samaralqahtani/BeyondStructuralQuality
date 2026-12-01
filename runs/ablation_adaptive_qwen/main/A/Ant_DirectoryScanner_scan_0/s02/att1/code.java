public void scan() throws IllegalStateException {
    synchronized (scanLock) {
        if (scanning) {
            waitForCompletion();
            if (illegal != null) {
                throw illegal;
            }
            return;
        }
        scanning = true;
    }
    
    File savedBase = basedir;
    try {
        performScan();
    } catch (IOException ex) {
        throw new BuildException(ex);
    } finally {
        cleanupScan(savedBase);
    }
}

private void waitForCompletion() {
    while (scanning) {
        try {
            scanLock.wait();
        } catch (InterruptedException e) {
            continue;
        }
    }
}

private void performScan() throws IOException {
    synchronized (this) {
        illegal = null;
        clearResults();
        setupDefaultPatterns();
        
        if (shouldSkipScan()) {
            return;
        }
        
        validateBaseDirectory();
        scanRootDirectory();
        checkIncludePatterns();
        clearCaches();
        restoreOriginalPatterns();
    }
}

private void setupDefaultPatterns() {
    boolean nullIncludes = (includes == null);
    includes = nullIncludes 
        ? new String[] {SelectorUtils.DEEP_TREE_MATCH} 
        : includes;
    boolean nullExcludes = (excludes == null);
    excludes = nullExcludes ? new String[0] : excludes;
}

private boolean shouldSkipScan() {
    if (basedir != null && !followSymlinks 
        && SYMLINK_UTILS.isSymbolicLink(basedir)) {
        notFollowedSymlinks.add(basedir.getAbsolutePath());
        basedir = null;
    }

    return basedir == null && includes.length > 0 && 
           includes[0].equals(SelectorUtils.DEEP_TREE_MATCH);
}

private void validateBaseDirectory() {
    if (basedir == null) {
        return;
    }
    
    if (!basedir.exists()) {
        if (errorOnMissingDir) {
            illegal = new IllegalStateException("basedir " + basedir 
                                                + DOES_NOT_EXIST_POSTFIX);
        } else {
            return; // Nothing to do - basedir does not exist
        }
    } else if (!basedir.isDirectory()) {
        illegal = new IllegalStateException("basedir " + basedir 
                                            + " is not a directory.");
    }
    
    if (illegal != null) {
        throw illegal;
    }
}

private void scanRootDirectory() {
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

private void cleanupScan(File savedBase) {
    basedir = savedBase;
    synchronized (scanLock) {
        scanning = false;
        scanLock.notifyAll();
    }
}