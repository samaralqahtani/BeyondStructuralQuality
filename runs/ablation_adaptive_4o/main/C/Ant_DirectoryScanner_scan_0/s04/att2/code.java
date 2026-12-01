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
            Thread.currentThread().interrupt();
        }
    }
}

private void initializeScanState() {
    illegal = null;
    clearResults();

    if (includes == null) {
        includes = new String[]{SelectorUtils.DEEP_TREE_MATCH};
    }
    if (excludes == null) {
        excludes = new String[0];
    }

    if (basedir != null && !followSymlinks) {
        try {
            if (SYMLINK_UTILS.isSymbolicLink(basedir)) {
                notFollowedSymlinks.add(basedir.getAbsolutePath());
                basedir = null;
            }
        } catch (IOException e) {
            throw new BuildException("Error checking symbolic link for " + basedir, e);
        }
    }
}

private void validateBaseDirectory() {
    if (basedir == null) {
        if (includes == null) {
            return;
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