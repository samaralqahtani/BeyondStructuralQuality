public void scan() throws IllegalStateException {
    if (!beginScan()) {
        return;
    }

    File savedBase = basedir;
    try {
        synchronized (this) {
            performScan();
        }
    } catch (IOException ex) {
        throw new BuildException(ex);
    } finally {
        basedir = savedBase;
        endScan();
    }
}

private boolean beginScan() {
    synchronized (scanLock) {
        if (scanning) {
            waitForCurrentScan();
            if (illegal != null) {
                throw illegal;
            }
            return false;
        }

        scanning = true;
        return true;
    }
}

private void waitForCurrentScan() {
    while (scanning) {
        try {
            scanLock.wait();
        } catch (InterruptedException ignored) {
            // Preserve the existing behavior and continue waiting.
        }
    }
}

private void endScan() {
    synchronized (scanLock) {
        scanning = false;
        scanLock.notifyAll();
    }
}

private void performScan() throws IOException {
    illegal = null;
    clearResults();

    boolean restoreIncludesToNull = includes == null;
    boolean restoreExcludesToNull = excludes == null;

    applyDefaultPatterns();

    try {
        excludeSymbolicLinkBaseDirectory();

        if (!isBaseDirectoryScannable(restoreIncludesToNull)) {
            return;
        }

        classifyBaseDirectory();
        checkIncludePatterns();
        clearCaches();
    } finally {
        if (restoreIncludesToNull) {
            includes = null;
        }
        if (restoreExcludesToNull) {
            excludes = null;
        }
    }
}

private void applyDefaultPatterns() {
    if (includes == null) {
        includes = new String[] {SelectorUtils.DEEP_TREE_MATCH};
    }
    if (excludes == null) {
        excludes = new String[0];
    }
}

private void excludeSymbolicLinkBaseDirectory() throws IOException {
    if (basedir != null
            && !followSymlinks
            && SYMLINK_UTILS.isSymbolicLink(basedir)) {
        notFollowedSymlinks.add(basedir.getAbsolutePath());
        basedir = null;
    }
}

private boolean isBaseDirectoryScannable(boolean includesWereNull) {
    if (basedir == null) {
        return !includesWereNull;
    }

    if (!basedir.exists()) {
        if (!errorOnMissingDir) {
            return false;
        }
        throw createIllegalStateException(
            "basedir " + basedir + DOES_NOT_EXIST_POSTFIX
        );
    }

    if (!basedir.isDirectory()) {
        throw createIllegalStateException(
            "basedir " + basedir + " is not a directory."
        );
    }

    return true;
}

private IllegalStateException createIllegalStateException(String message) {
    illegal = new IllegalStateException(message);
    return illegal;
}

private void classifyBaseDirectory() {
    if (!isIncluded(TokenizedPath.EMPTY_PATH)) {
        dirsNotIncluded.addElement("");
        return;
    }

    if (isExcluded(TokenizedPath.EMPTY_PATH)) {
        dirsExcluded.addElement("");
        return;
    }

    if (isSelected("", basedir)) {
        dirsIncluded.addElement("");
    } else {
        dirsDeselected.addElement("");
    }
}