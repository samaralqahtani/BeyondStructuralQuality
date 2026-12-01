public void scan() throws IllegalStateException {
    beginScan();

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

private void beginScan() {
    synchronized (scanLock) {
        while (scanning) {
            try {
                scanLock.wait();
            } catch (InterruptedException ex) {
                // Preserve the original behavior and continue waiting.
            }
        }

        if (illegal != null) {
            throw illegal;
        }
        scanning = true;
    }
}

private void endScan() {
    synchronized (scanLock) {
        scanning = false;
        scanLock.notifyAll();
    }
}

private synchronized void performScan() throws IOException {
    illegal = null;
    clearResults();

    boolean nullIncludes = includes == null;
    boolean nullExcludes = excludes == null;
    setDefaultPatterns(nullIncludes, nullExcludes);

    ignoreSymbolicLinkBaseDirectory();

    if (!isValidBaseDirectory(nullIncludes)) {
        return;
    }

    accountForBaseDirectory();
    checkIncludePatterns();
    clearCaches();

    restorePatterns(nullIncludes, nullExcludes);
}

private void setDefaultPatterns(boolean nullIncludes, boolean nullExcludes) {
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

private void ignoreSymbolicLinkBaseDirectory() throws IOException {
    if (basedir != null
        && !followSymlinks
        && SYMLINK_UTILS.isSymbolicLink(basedir)) {
        notFollowedSymlinks.add(basedir.getAbsolutePath());
        basedir = null;
    }
}

private boolean isValidBaseDirectory(boolean nullIncludes) {
    if (basedir == null) {
        return !nullIncludes;
    }

    if (!basedir.exists()) {
        if (!errorOnMissingDir) {
            return false;
        }
        illegal = new IllegalStateException(
            "basedir " + basedir + DOES_NOT_EXIST_POSTFIX);
    } else if (!basedir.isDirectory()) {
        illegal = new IllegalStateException(
            "basedir " + basedir + " is not a directory.");
    }

    if (illegal != null) {
        throw illegal;
    }
    return true;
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