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
            initializeScanState();
            validateBaseDirectory();

            if (illegal != null) {
                throw illegal;
            }

            processBaseDirectory();
            checkIncludePatterns();
            clearCaches();
        }
    } catch (IOException ex) {
        throw new BuildException(ex);
    } finally {
        restoreBaseDirectory(savedBase);
        finalizeScan();
    }
}

private void waitForScanCompletion() {
    while (scanning) {
        try {
            scanLock.wait();
        } catch (InterruptedException e) {
            // Continue waiting
        }
    }
}

private void initializeScanState() {
    illegal = null;
    clearResults();

    boolean nullIncludes = (includes == null);
    includes = nullIncludes ? new String[]{SelectorUtils.DEEP_TREE_MATCH} : includes;

    boolean nullExcludes = (excludes == null);
    excludes = nullExcludes ? new String[0] : excludes;

    if (basedir != null && !followSymlinks && SYMLINK_UTILS.isSymbolicLink(basedir)) {
        notFollowedSymlinks.add(basedir.getAbsolutePath());
        basedir = null;
    }
}

private void validateBaseDirectory() {
    if (basedir == null) {
        if (includes == null) {
            return; // Nothing to do
        }
    } else {
        if (!basedir.exists()) {
            handleMissingBaseDirectory();
        } else if (!basedir.isDirectory()) {
            illegal = new IllegalStateException("basedir " + basedir + " is not a directory.");
        }
    }
}

private void handleMissingBaseDirectory() {
    if (errorOnMissingDir) {
        illegal = new IllegalStateException("basedir " + basedir + DOES_NOT_EXIST_POSTFIX);
    } else {
        // Nothing to do - basedir does not exist
    }
}

private void processBaseDirectory() {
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

private void restoreBaseDirectory(File savedBase) {
    basedir = savedBase;
}

private void finalizeScan() {
    synchronized (scanLock) {
        scanning = false;
        scanLock.notifyAll();
    }
}