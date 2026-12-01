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
            illegal = null;
            clearResults();
            boolean[] nullFlags = setDefaultIncludesAndExcludes();
            handleBaseDirSymlink();
            handleBaseDirExistence();
            if (basedir == null) {
                return;
            }
            handleIncludedDirs();
            checkIncludePatterns();
            clearCaches();
            resetIncludesAndExcludes(nullFlags);
        }
    } catch (IOException ex) {
        throw new BuildException(ex);
    } finally {
        basedir = savedBase;
        endScan();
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

private boolean[] setDefaultIncludesAndExcludes() {
    boolean nullIncludes = (includes == null);
    includes = nullIncludes ? new String[]{SelectorUtils.DEEP_TREE_MATCH} : includes;
    boolean nullExcludes = (excludes == null);
    excludes = nullExcludes ? new String[0] : excludes;
    return new boolean[]{nullIncludes, nullExcludes};
}

private void handleBaseDirSymlink() throws IOException {
    if (basedir != null && !followSymlinks && SYMLINK_UTILS.isSymbolicLink(basedir)) {
        notFollowedSymlinks.add(basedir.getAbsolutePath());
        basedir = null;
    }
}

private void handleBaseDirExistence() {
    if (basedir != null) {
        if (!basedir.exists()) {
            if (errorOnMissingDir) {
                illegal = new IllegalStateException("basedir " + basedir + DOES_NOT_EXIST_POSTFIX);
            } else {
                basedir = null;
            }
        } else if (!basedir.isDirectory()) {
            illegal = new IllegalStateException("basedir " + basedir + " is not a directory.");
        }
        if (illegal != null) {
            throw illegal;
        }
    }
}

private void handleIncludedDirs() {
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

private void resetIncludesAndExcludes(boolean[] nullFlags) {
    includes = nullFlags[0] ? null : includes;
    excludes = nullFlags[1] ? null : excludes;
}

private void endScan() {
    synchronized (scanLock) {
        scanning = false;
        scanLock.notifyAll();
    }
}