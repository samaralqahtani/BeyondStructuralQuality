public void scan() throws IllegalStateException {
    synchronized (scanLock) {
        if (scanning) {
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
            initializeScan();
            if (!validateBaseDir()) {
                return;
            }
            processBaseDir();
            checkIncludePatterns();
            clearCaches();
        }
    } finally {
        finalizeScan(savedBase);
    }
}

private void waitForScanToComplete() {
    while (scanning) {
        try {
            scanLock.wait();
        } catch (InterruptedException e) {
            // Continue waiting
        }
    }
}

private void initializeScan() {
    illegal = null;
    clearResults();
    setDefaultIncludeExcludePatterns();
    handleSymbolicLinkBaseDir();
}

private void setDefaultIncludeExcludePatterns() {
    boolean nullIncludes = (includes == null);
    includes = nullIncludes ? new String[]{SelectorUtils.DEEP_TREE_MATCH} : includes;
    boolean nullExcludes = (excludes == null);
    excludes = nullExcludes ? new String[0] : excludes;
}

private void handleSymbolicLinkBaseDir() {
    if (basedir != null && !followSymlinks) {
        try {
            if (SYMLINK_UTILS.isSymbolicLink(basedir)) {
                notFollowedSymlinks.add(basedir.getAbsolutePath());
                basedir = null;
            }
        } catch (IOException e) {
            throw new BuildException("Error checking symbolic link for base directory", e);
        }
    }
}

private boolean validateBaseDir() {
    if (basedir == null) {
        return includes != null;
    }

    if (!basedir.exists()) {
        if (errorOnMissingDir) {
            illegal = new IllegalStateException("basedir " + basedir + DOES_NOT_EXIST_POSTFIX);
        }
        return false;
    }

    if (!basedir.isDirectory()) {
        illegal = new IllegalStateException("basedir " + basedir + " is not a directory.");
        return false;
    }

    if (illegal != null) {
        throw illegal;
    }

    return true;
}

private void processBaseDir() {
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

private void finalizeScan(File savedBase) {
    basedir = savedBase;
    synchronized (scanLock) {
        scanning = false;
        scanLock.notifyAll();
    }
}