public void scan() throws IllegalStateException {
    synchronized (scanLock) {
        waitForScanToComplete();
        if (illegal != null) {
            throw illegal;
        }
    }
    File savedBase = basedir;
    try {
        synchronized (this) {
            prepareForScan();
            checkBaseDir();
            if (basedir != null) {
                processBaseDir();
            }
            finalizeScan();
        }
    } catch (IOException ex) {
        throw new BuildException(ex);
    } finally {
        restoreBaseDir(savedBase);
    }
}

private void waitForScanToComplete() throws InterruptedException {
    if (scanning) {
        while (scanning) {
            try {
                scanLock.wait();
            } catch (InterruptedException e) {
                continue;
            }
        }
        return;
    }
    scanning = true;
}

private void prepareForScan() {
    illegal = null;
    clearResults();
    setIncludesAndExcludes();
}

private void setIncludesAndExcludes() {
    boolean nullIncludes = (includes == null);
    includes = nullIncludes ? new String[]{SelectorUtils.DEEP_TREE_MATCH} : includes;
    boolean nullExcludes = (excludes == null);
    excludes = nullExcludes ? new String[0] : excludes;
}

private void checkBaseDir() {
    if (basedir != null && !followSymlinks && SYMLINK_UTILS.isSymbolicLink(basedir)) {
        notFollowedSymlinks.add(basedir.getAbsolutePath());
        basedir = null;
    }
}

private void processBaseDir() {
    if (!basedir.exists()) {
        handleMissingBaseDir();
    } else if (!basedir.isDirectory()) {
        illegal = new IllegalStateException("basedir " + basedir + " is not a directory.");
    }
    if (illegal != null) {
        throw illegal;
    }
    processIncludedDirectories();
    checkIncludePatterns();
    clearCaches();
}

private void handleMissingBaseDir() {
    if (errorOnMissingDir) {
        illegal = new IllegalStateException("basedir " + basedir + DOES_NOT_EXIST_POSTFIX);
    } else {
        return;
    }
}

private void processIncludedDirectories() {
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

private void finalizeScan() {
    boolean nullIncludes = (includes == null);
    boolean nullExcludes = (excludes == null);
    includes = nullIncludes ? null : includes;
    excludes = nullExcludes ? null : excludes;
}

private void restoreBaseDir(File savedBase) {
    basedir = savedBase;
    synchronized (scanLock) {
        scanning = false;
        scanLock.notifyAll();
    }
}