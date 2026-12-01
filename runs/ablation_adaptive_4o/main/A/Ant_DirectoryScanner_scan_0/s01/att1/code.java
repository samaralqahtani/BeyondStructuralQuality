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
            resetIncludeExcludeDefaults();
        }
    } catch (IOException ex) {
        throw new BuildException(ex);
    } finally {
        restoreBaseDirectory(savedBase);
        completeScan();
    }
}

private void waitForScanCompletion() {
    while (scanning) {
        try {
            scanLock.wait();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); // Restore interrupt status
        }
    }
}

private void initializeScanState() {
    illegal = null;
    clearResults();

    if (includes == null) {
        includes = new String[] { SelectorUtils.DEEP_TREE_MATCH };
    }
    if (excludes == null) {
        excludes = new String[0];
    }

    if (basedir != null && !followSymlinks && SYMLINK_UTILS.isSymbolicLink(basedir)) {
        notFollowedSymlinks.add(basedir.getAbsolutePath());
        basedir = null;
    }
}

private void validateBaseDirectory() {
    if (basedir == null) {
        if (includes == null) {
            return; // No base directory and no includes, nothing to do
        }
    } else {
        if (!basedir.exists()) {
            if (errorOnMissingDir) {
                illegal = new IllegalStateException("basedir " + basedir + DOES_NOT_EXIST_POSTFIX);
            }
        } else if (!basedir.isDirectory()) {
            illegal = new IllegalStateException("basedir " + basedir + " is not a directory.");
        }
    }
}

private void processBaseDirectory() {
    if (basedir == null) {
        return;
    }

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

private void resetIncludeExcludeDefaults() {
    includes = (includes.length == 0) ? null : includes;
    excludes = (excludes.length == 0) ? null : excludes;
    clearCaches();
}

private void restoreBaseDirectory(File savedBase) {
    basedir = savedBase;
}

private void completeScan() {
    synchronized (scanLock) {
        scanning = false;
        scanLock.notifyAll();
    }
}