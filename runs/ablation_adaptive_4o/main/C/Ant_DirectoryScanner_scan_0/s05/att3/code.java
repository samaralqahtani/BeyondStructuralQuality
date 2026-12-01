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
            if (!validateBaseDirectory()) {
                return; // Exit early if base directory is invalid
            }
            processBaseDirectory();
            checkIncludePatterns();
            clearCaches();
        }
    } catch (IOException e) {
        throw new BuildException("Error checking symbolic link for base directory", e);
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

private void initializeScanState() throws IOException {
    illegal = null;
    clearResults();

    includes = (includes == null) ? new String[]{SelectorUtils.DEEP_TREE_MATCH} : includes;
    excludes = (excludes == null) ? new String[0] : excludes;

    if (basedir != null && !followSymlinks && SYMLINK_UTILS.isSymbolicLink(basedir)) {
        notFollowedSymlinks.add(basedir.getAbsolutePath());
        basedir = null;
    }
}

private boolean validateBaseDirectory() {
    if (basedir == null) {
        return includes != null; // If no base directory and no includes, nothing to do
    }

    if (!basedir.exists()) {
        handleMissingBaseDirectory();
        return false;
    }

    if (!basedir.isDirectory()) {
        illegal = new IllegalStateException("basedir " + basedir + " is not a directory.");
        throw illegal;
    }

    return true;
}

private void handleMissingBaseDirectory() {
    if (errorOnMissingDir) {
        illegal = new IllegalStateException("basedir " + basedir + DOES_NOT_EXIST_POSTFIX);
        throw illegal;
    }
    // Nothing to do - basedir does not exist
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