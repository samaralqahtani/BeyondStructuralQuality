public void scan() throws IllegalStateException {
    synchronized (scanLock) {
        handleScanning();
    }
}

private void handleScanning() throws IllegalStateException {
    if (isScanning()) {
        waitForScanning();
        if (illegal != null) {
            throw illegal;
        }
        return;
    }
    scanning = true;

    File savedBase = basedir;
    try {
        synchronized (this) {
            prepareForScanning();
            if (isBasedirInvalid()) {
                return;
            }
            processDirectories();
            finalizeScanning();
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
    handleSymbolicLinks();
}

private void setDefaultIncludesExcludes() {
    boolean nullIncludes = (includes == null);
    includes = nullIncludes ? new String[]{SelectorUtils.DEEP_TREE_MATCH} : includes;
    boolean nullExcludes = (excludes == null);
    excludes = nullExcludes ? new String[0] : excludes;
}

private void handleSymbolicLinks() {
    if (basedir != null && !followSymlinks && SYMLINK_UTILS.isSymbolicLink(basedir)) {
        notFollowedSymlinks.add(basedir.getAbsolutePath());
        basedir = null;
    }
}

private boolean isBasedirInvalid() {
    if (basedir == null) {
        return areIncludesNull();
    } else {
        return isBasedirNotExistingOrNotDirectory();
    }
}

private boolean areIncludesNull() {
    return includes == null;
}

private boolean isBasedirNotExistingOrNotDirectory() {
    if (!basedir.exists()) {
        if (errorOnMissingDir) {
            illegal = new IllegalStateException("basedir " + basedir + DOES_NOT_EXIST_POSTFIX);
        } else {
            return true;
        }
    } else if (!basedir.isDirectory()) {
        illegal = new IllegalStateException("basedir " + basedir + " is not a" + " directory.");
    }
    if (illegal != null) {
        throw illegal;
    }
    return false;
}

private void processDirectories() {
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
    checkIncludePatterns();
}

private void finalizeScanning() {
    clearCaches();
    resetIncludesExcludes();
}

private void resetIncludesExcludes() {
    includes = areIncludesNull() ? null : includes;
    excludes = areExcludesNull() ? null : excludes;
}

private boolean areExcludesNull() {
    return excludes == null;
}

private void endScanning() {
    scanning = false;
    scanLock.notifyAll();
}