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

        setupIncludesExcludes();
        handleSymbolicLinkBaseDir();
        
        if (!isValidBaseDirectory()) {
            return;
        }
        
        processRootDirectory();
        checkIncludePatterns();
        clearCaches();
        
        // Restore original includes/excludes arrays
        boolean nullIncludes = (includes == null);
        boolean nullExcludes = (excludes == null);
        includes = nullIncludes ? null : includes;
        excludes = nullExcludes ? null : excludes;
    }
}

private void setupIncludesExcludes() {
    boolean nullIncludes = (includes == null);
    includes = nullIncludes ? new String[]{SelectorUtils.DEEP_TREE_MATCH} : includes;
    
    boolean nullExcludes = (excludes == null);
    excludes = nullExcludes ? new String[0] : excludes;
}

private void handleSymbolicLinkBaseDir() {
    if (basedir != null && !followSymlinks && SYMLINK_UTILS.isSymbolicLink(basedir)) {
        notFollowedSymlinks.add(basedir.getAbsolutePath());
        basedir = null;
    }
}

private boolean isValidBaseDirectory() {
    if (basedir == null) {
        // if no basedir and no includes, nothing to do:
        boolean nullIncludes = (includes == null);
        if (nullIncludes) {
            return false;
        }
    } else {
        if (!basedir.exists()) {
            if (errorOnMissingDir) {
                illegal = new IllegalStateException("basedir " + basedir + DOES_NOT_EXIST_POSTFIX);
            } else {
                // Nothing to do - basedir does not exist
                return false;
            }
        } else if (!basedir.isDirectory()) {
            illegal = new IllegalStateException("basedir " + basedir + " is not a directory.");
        }
        
        if (illegal != null) {
            throw illegal;
        }
    }
    return true;
}

private void processRootDirectory() {
    TokenizedPath emptyPath = TokenizedPath.EMPTY_PATH;
    
    if (isIncluded(emptyPath)) {
        if (!isExcluded(emptyPath)) {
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