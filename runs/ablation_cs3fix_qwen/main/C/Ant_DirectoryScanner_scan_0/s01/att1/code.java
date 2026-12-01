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

        prepareIncludesExcludes();
        handleSymbolicLinkBaseDir();
        
        if (!canProceedWithScan()) {
            return;
        }
        
        validateBaseDir();
        
        processRootDirectory();
        checkIncludePatterns();
        clearCaches();
        
        restoreIncludesExcludes();
    }
}

private void prepareIncludesExcludes() {
    boolean nullIncludes = (includes == null);
    includes = nullIncludes ? new String[] {SelectorUtils.DEEP_TREE_MATCH} : includes;
    boolean nullExcludes = (excludes == null);
    excludes = nullExcludes ? new String[0] : excludes;
}

private void handleSymbolicLinkBaseDir() {
    if (basedir != null && !followSymlinks && SYMLINK_UTILS.isSymbolicLink(basedir)) {
        notFollowedSymlinks.add(basedir.getAbsolutePath());
        basedir = null;
    }
}

private boolean canProceedWithScan() {
    if (basedir == null) {
        // if no basedir and no includes, nothing to do:
        return includes != null && includes.length > 0;
    }
    return true;
}

private void validateBaseDir() {
    if (basedir != null) {
        if (!basedir.exists()) {
            if (errorOnMissingDir) {
                illegal = new IllegalStateException("basedir " + basedir + DOES_NOT_EXIST_POSTFIX);
            } else {
                // Nothing to do - basedir does not exist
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

private void restoreIncludesExcludes() {
    boolean nullIncludes = (includes == null || Arrays.equals(includes, new String[] {SelectorUtils.DEEP_TREE_MATCH}));
    includes = nullIncludes ? null : includes;
    boolean nullExcludes = (excludes != null && excludes.length == 0);
    excludes = nullExcludes ? null : excludes;
}