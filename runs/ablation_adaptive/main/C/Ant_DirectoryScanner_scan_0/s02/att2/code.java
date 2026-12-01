private boolean nullIncludes;
private boolean nullExcludes;

public void scan() throws IllegalStateException {
    synchronized (scanLock) {
        handleScanning();
        if (illegal != null) {
            throw illegal;
        }
    }
}

private void handleScanning() throws IOException {
    if (scanning) {
        waitForScanning();
        return;
    }
    scanning = true;
    File savedBase = basedir;
    try {
        synchronized (this) {
            prepareForScanning();
            checkBaseDir(savedBase);
            if (isIncluded(TokenizedPath.EMPTY_PATH)) {
                handleIncludedBaseDir();
            } else {
                dirsNotIncluded.addElement("");
            }
            finalizeScanning();
        }
    } catch (IOException ex) {
        throw new BuildException(ex);
    } finally {
        resetScanning(savedBase);
    }
}

private void waitForScanning() {
    while (scanning) {
        try {
            scanLock.wait();
        } catch (InterruptedException e) {
            continue;
        }
    }
}

private void prepareForScanning() {
    illegal = null;
    clearResults();
    setDefaultIncludesExcludes();
    handleSymlinks();
}

private void setDefaultIncludesExcludes() {
    nullIncludes = (includes == null);
    includes = nullIncludes ? new String[]{SelectorUtils.DEEP_TREE_MATCH} : includes;
    nullExcludes = (excludes == null);
    excludes = nullExcludes ? new String[0] : excludes;
}

private void handleSymlinks() {
    if (basedir != null && !followSymlinks && SYMLINK_UTILS.isSymbolicLink(basedir)) {
        notFollowedSymlinks.add(basedir.getAbsolutePath());
        basedir = null;
    }
}

private void checkBaseDir(File savedBase) {
    if (basedir == null) {
        return;
    }
    if (!basedir.exists()) {
        handleBaseDirDoesNotExist();
    } else if (!basedir.isDirectory()) {
        illegal = new IllegalStateException("basedir " + basedir + " is not a directory.");
    }
    if (illegal != null) {
        throw illegal;
    }
}

private void handleBaseDirDoesNotExist() {
    if (errorOnMissingDir) {
        illegal = new IllegalStateException("basedir " + basedir + DOES_NOT_EXIST_POSTFIX);
    } else {
        // Nothing to do - basedir does not exist
        return;
    }
}

private void handleIncludedBaseDir() {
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

private void finalizeScanning() {
    checkIncludePatterns();
    clearCaches();
    resetIncludesExcludes();
}

private void resetIncludesExcludes() {
    includes = nullIncludes ? null : includes;
    excludes = nullExcludes ? null : excludes;
}

private void resetScanning(File savedBase) {
    basedir = savedBase;
    synchronized (scanLock) {
        scanning = false;
        scanLock.notifyAll();
    }
}