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
        basedir = savedBase;
        synchronized (scanLock) {
            scanning = false;
            scanLock.notifyAll();
        }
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
        
        // Store original state for restoration
        boolean nullIncludes = (includes == null);
        boolean nullExcludes = (excludes == null);
        
        setupPatterns();
        handleSymbolicLinks();
        
        if (!isValidBaseDirectory(nullIncludes)) {
            // Restore original state before returning
            includes = nullIncludes ? null : includes;
            excludes = nullExcludes ? null : excludes;
            return;
        }
        
        processRootDirectory();
        checkIncludePatterns();
        clearCaches();
        
        // Restore original includes/excludes state
        includes = nullIncludes ? null : includes;
        excludes = nullExcludes ? null : excludes;
    }
}

private void setupPatterns() {
    if (includes == null) {
        includes = new String[] {SelectorUtils.DEEP_TREE_MATCH};
    }
    if (excludes == null) {
        excludes = new String[0];
    }
}

private void handleSymbolicLinks() {
    if (basedir != null && !followSymlinks 
        && SYMLINK_UTILS.isSymbolicLink(basedir)) {
        notFollowedSymlinks.add(basedir.getAbsolutePath());
        basedir = null;
    }
}

private boolean isValidBaseDirectory(boolean nullIncludes) {
    if (basedir == null) {
        return !nullIncludes;
    }
    
    if (!basedir.exists()) {
        if (errorOnMissingDir) {
            illegal = new IllegalStateException("basedir " 
                                                + basedir 
                                                + DOES_NOT_EXIST_POSTFIX);
        } else {
            return false;
        }
    } else if (!basedir.isDirectory()) {
        illegal = new IllegalStateException("basedir " 
                                            + basedir 
                                            + " is not a" 
                                            + " directory.");
    }
    
    if (illegal != null) {
        throw illegal;
    }
    
    return true;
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