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

        setupPatterns();
        handleSymbolicLinkBaseDir();
        
        if (shouldSkipScan()) {
            return;
        }
        
        validateBaseDir();
        
        processRootDirectory();
        checkIncludePatterns();
        clearCaches();
        
        restoreOriginalPatterns();
    }
}

private void setupPatterns() {
    boolean nullIncludes = (includes == null);
    includes = nullIncludes 
        ? new String[] {SelectorUtils.DEEP_TREE_MATCH} : includes;
    boolean nullExcludes = (excludes == null);
    excludes = nullExcludes ? new String[0] : excludes;
}

private void handleSymbolicLinkBaseDir() {
    if (basedir != null && !followSymlinks
        && SYMLINK_UTILS.isSymbolicLink(basedir)) {
        notFollowedSymlinks.add(basedir.getAbsolutePath());
        basedir = null;
    }
}

private boolean shouldSkipScan() {
    return basedir == null && includes.length == 1 
        && SelectorUtils.DEEP_TREE_MATCH.equals(includes[0]);
}

private void validateBaseDir() {
    if (basedir != null) {
        if (!basedir.exists()) {
            if (errorOnMissingDir) {
                illegal = new IllegalStateException("basedir "
                    + basedir
                    + DOES_NOT_EXIST_POSTFIX);
            } else {
                return; // Nothing to do - basedir does not exist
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