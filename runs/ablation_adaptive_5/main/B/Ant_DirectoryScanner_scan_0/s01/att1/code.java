public void scan() throws IllegalStateException {
    if (!beginScan()) {
        return;
    }

    File savedBase = basedir;
    try {
        performScan();
    } catch (IOException ex) {
        throw new BuildException(ex);
    } finally {
        basedir = savedBase;
        endScan();
    }
}

private boolean beginScan() throws IllegalStateException {
    synchronized (scanLock) {
        if (scanning) {
            waitForScanToFinish();
            if (illegal != null) {
                throw illegal;
            }
            return false;
        }

        scanning = true;
        return true;
    }
}

private void waitForScanToFinish() {
    while (scanning) {
        try {
            scanLock.wait();
        } catch (InterruptedException ex) {
            // Preserve the original behavior and continue waiting.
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
    synchronized (this) {
        illegal = null;
        clearResults();

        boolean nullIncludes = includes == null;
        boolean nullExcludes = excludes == null;

        initializePatterns(nullIncludes, nullExcludes);

        try {
            if (!prepareBaseDirectory(nullIncludes)) {
                return;
            }

            accountForBaseDirectory();
            checkIncludePatterns();
        } finally {
            clearCaches();
            restorePatterns(nullIncludes, nullExcludes);
        }
    }
}

private void initializePatterns(boolean nullIncludes, boolean nullExcludes) {
    if (nullIncludes) {
        includes = new String[] {SelectorUtils.DEEP_TREE_MATCH};
    }
    if (nullExcludes) {
        excludes = new String[0];
    }
}

private void restorePatterns(boolean nullIncludes, boolean nullExcludes) {
    if (nullIncludes) {
        includes = null;
    }
    if (nullExcludes) {
        excludes = null;
    }
}

private boolean prepareBaseDirectory(boolean nullIncludes)
    throws IOException {
    ignoreSymbolicLinkBaseDirectory();

    if (basedir == null) {
        return !nullIncludes;
    }

    if (!basedir.exists()) {
        return handleMissingBaseDirectory();
    }

    if (!basedir.isDirectory()) {
        illegal = new IllegalStateException("basedir " + basedir
                                            + " is not a directory.");
        throw illegal;
    }

    return true;
}

private void ignoreSymbolicLinkBaseDirectory() throws IOException {
    if (basedir != null && !followSymlinks
        && SYMLINK_UTILS.isSymbolicLink(basedir)) {
        notFollowedSymlinks.add(basedir.getAbsolutePath());
        basedir = null;
    }
}

private boolean handleMissingBaseDirectory() {
    if (!errorOnMissingDir) {
        return false;
    }

    illegal = new IllegalStateException("basedir " + basedir
                                        + DOES_NOT_EXIST_POSTFIX);
    throw illegal;
}

private void accountForBaseDirectory() {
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