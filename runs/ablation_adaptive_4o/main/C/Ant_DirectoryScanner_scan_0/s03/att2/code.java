public void scan() throws IllegalStateException {
    synchronized (scanLock) {
        if (scanning) {
            waitForScanCompletion();
            if (illegal != null) {
                throw illegal;
            }
            return;
        }
        scanning = true;
    }

    File savedBase = basedir;
    try {
        synchronized (this) {
            initializeScan();
            if (basedir == null) {
                handleNullBaseDir();
                return;
            }
            validateBaseDir();
            if (illegal != null) {
                throw illegal;
            }
            processBaseDir();
            checkIncludePatterns();
            clearCaches();
        }
    } finally {
        restoreBaseDir(savedBase);
    }
}

private void waitForScanCompletion() {
    while (scanning) {
        try {
            scanLock.wait();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

private void initializeScan() {
    illegal = null;
    clearResults();
    setupDefaultIncludesExcludes();
    handleSymbolicLinkBaseDir();
}

private void setupDefaultIncludesExcludes() {
    boolean nullIncludes = (includes == null);
    includes = nullIncludes ? new String[]{SelectorUtils.DEEP_TREE_MATCH} : includes;
    boolean nullExcludes = (excludes == null);
    excludes = nullExcludes ? new String[0] : excludes;
}

private void handleSymbolicLinkBaseDir() {
    try {
        if (basedir != null && !followSymlinks && SYMLINK_UTILS.isSymbolicLink(basedir)) {
            notFollowedSymlinks.add(basedir.getAbsolutePath());
            basedir = null;
        }
    } catch (IOException e) {
        throw new BuildException("Error checking symbolic link for base directory", e);
    }
}

private void handleNullBaseDir() {
    if (includes == null) {
        return;
    }
}

private void validateBaseDir() {
    if (!basedir.exists()) {
        handleMissingBaseDir();
    } else if (!basedir.isDirectory()) {
        illegal = new IllegalStateException("basedir " + basedir + " is not a directory.");
    }
}

private void handleMissingBaseDir() {
    if (errorOnMissingDir) {
        illegal = new IllegalStateException("basedir " + basedir + DOES_NOT_EXIST_POSTFIX);
    }
}

private void processBaseDir() {
    if (isIncluded(TokenizedPath.EMPTY_PATH)) {
        processIncludedBaseDir();
    } else {
        dirsNotIncluded.addElement("");
    }
}

private void processIncludedBaseDir() {
    if (!isExcluded(TokenizedPath.EMPTY_PATH)) {
        if (isSelected("", basedir)) {
            dirsIncluded.addElement("");
        } else {
            dirsDeselected.addElement("");
        }
    } else {
        dirsExcluded.addElement("");
    }
}

private void restoreBaseDir(File savedBase) {
    basedir = savedBase;
    synchronized (scanLock) {
        scanning = false;
        scanLock.notifyAll();
    }
}