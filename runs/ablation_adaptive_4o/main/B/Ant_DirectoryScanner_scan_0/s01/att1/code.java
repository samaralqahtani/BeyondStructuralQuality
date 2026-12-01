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

            if (basedir != null && !followSymlinks && SYMLINK_UTILS.isSymbolicLink(basedir)) {
                handleSymbolicLinkBaseDir();
            }

            if (!validateBaseDir()) {
                return;
            }

            processBaseDir();
            checkIncludePatterns();
            clearCaches();
        }
    } catch (IOException ex) {
        throw new BuildException(ex);
    } finally {
        finalizeScan(savedBase);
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

private void initializeScan() {
    illegal = null;
    clearResults();

    includes = (includes == null) ? new String[]{SelectorUtils.DEEP_TREE_MATCH} : includes;
    excludes = (excludes == null) ? new String[0] : excludes;
}

private void handleSymbolicLinkBaseDir() {
    notFollowedSymlinks.add(basedir.getAbsolutePath());
    basedir = null;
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