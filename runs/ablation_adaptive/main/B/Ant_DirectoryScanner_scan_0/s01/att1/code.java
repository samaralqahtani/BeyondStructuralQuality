public void scan() throws IllegalStateException {
    synchronized (scanLock) {
        if (isScanning()) {
            waitForScanToComplete();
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
            resetIllegalStateException();
            clearResults();
            setDefaultIncludesAndExcludes();
            handleBaseDirSymlink();
            handleBaseDirErrors();
            if (isIncluded(TokenizedPath.EMPTY_PATH)) {
                handleIncludedEmptyPath();
            } else {
                dirsNotIncluded.addElement("");
            }
            checkIncludePatterns();
            clearCaches();
            resetIncludesAndExcludes();
        }
    } catch (IOException ex) {
        throw new BuildException(ex);
    } finally {
        basedir = savedBase;
        endScanning();
    }
}

private boolean isScanning() {
    return scanning;
}

private void waitForScanToComplete() throws InterruptedException {
    while (scanning) {
        try {
            scanLock.wait();
        } catch (InterruptedException e) {
            continue;
        }
    }
}

private void resetIllegalStateException() {
    illegal = null;
}

private void setDefaultIncludesAndExcludes() {
    boolean nullIncludes = (includes == null);
    includes = nullIncludes ? new String[] {SelectorUtils.DEEP_TREE_MATCH} : includes;
    boolean nullExcludes = (excludes == null);
    excludes = nullExcludes ? new String[0] : excludes;
}

private void handleBaseDirSymlink() throws IOException {
    if (basedir != null && !followSymlinks && SYMLINK_UTILS.isSymbolicLink(basedir)) {
        notFollowedSymlinks.add(basedir.getAbsolutePath());
        basedir = null;
    }
}

private void handleBaseDirErrors() {
    if (basedir == null) {
        return;
    } else if (!basedir.exists()) {
        if (errorOnMissingDir) {
            illegal = new IllegalStateException("basedir " + basedir + DOES_NOT_EXIST_POSTFIX);
        } else {
            return;
        }
    } else if (!basedir.isDirectory()) {
        illegal = new IllegalStateException("basedir " + basedir + " is not a" + " directory.");
    }
    if (illegal != null) {
        throw illegal;
    }
}

private void handleIncludedEmptyPath() {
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

private void resetIncludesAndExcludes() {
    includes = nullIncludes ? null : includes;
    excludes = nullExcludes ? null : excludes;
}

private void endScanning() {
    synchronized (scanLock) {
        scanning = false;
        scanLock.notifyAll();
    }
}