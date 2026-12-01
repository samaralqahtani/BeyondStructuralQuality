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
        if (!scanning) {
            scanning = true;
            return true;
        }

        while (scanning) {
            try {
                scanLock.wait();
            } catch (InterruptedException ex) {
                // Preserve the existing behavior and continue waiting.
            }
        }

        if (illegal != null) {
            throw illegal;
        }
        return false;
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

    boolean nullIncludes = includes == null;
    boolean nullExcludes = excludes == null;

    includes = nullIncludes
        ? new String[] {SelectorUtils.DEEP_TREE_MATCH}
        : includes;
    excludes = nullExcludes ? new String[0] : excludes;

    try {
        excludeSymbolicLinkBaseDirectory();

        if (!isBaseDirectoryValid(nullIncludes)) {
            return;
        }

        accountForBaseDirectory();
        checkIncludePatterns();
    } finally {
        clearCaches();
        includes = nullIncludes ? null : includes;
        excludes = nullExcludes ? null : excludes;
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

private boolean isBaseDirectoryValid(boolean nullIncludes) {
    if (basedir == null) {
        return !nullIncludes;
    }

    if (!basedir.exists()) {
        if (!errorOnMissingDir) {
            return false;
        }
        failScan("basedir " + basedir + DOES_NOT_EXIST_POSTFIX);
    }

    if (!basedir.isDirectory()) {
        failScan("basedir " + basedir + " is not a directory.");
    }

    return true;
}

private void failScan(String message) {
    illegal = new IllegalStateException(message);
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