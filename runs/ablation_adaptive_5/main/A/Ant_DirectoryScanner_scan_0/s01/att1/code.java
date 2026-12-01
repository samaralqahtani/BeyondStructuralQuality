public void scan() throws IllegalStateException {
    if (!acquireScan()) {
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
        releaseScan();
    }
}

private boolean acquireScan() {
    synchronized (scanLock) {
        if (!scanning) {
            scanning = true;
            return true;
        }

        while (scanning) {
            try {
                scanLock.wait();
            } catch (InterruptedException ignored) {
                // Preserve the existing behavior of waiting for the scan.
            }
        }

        if (illegal != null) {
            throw illegal;
        }
        return false;
    }
}

private void releaseScan() {
    synchronized (scanLock) {
        scanning = false;
        scanLock.notifyAll();
    }
}

private void performScan() throws IOException {
    illegal = null;
    clearResults();

    boolean restoreNullIncludes = includes == null;
    boolean restoreNullExcludes = excludes == null;

    try {
        initializePatterns(restoreNullIncludes, restoreNullExcludes);

        if (!prepareBaseDirectory(restoreNullIncludes)) {
            return;
        }

        classifyBaseDirectory();
        checkIncludePatterns();
        clearCaches();
    } finally {
        if (restoreNullIncludes) {
            includes = null;
        }
        if (restoreNullExcludes) {
            excludes = null;
        }
    }
}

private void initializePatterns(boolean nullIncludes, boolean nullExcludes) {
    if (nullIncludes) {
        includes = new String[] { SelectorUtils.DEEP_TREE_MATCH };
    }
    if (nullExcludes) {
        excludes = new String[0];
    }
}

private boolean prepareBaseDirectory(boolean nullIncludes) throws IOException {
    excludeSymbolicBaseDirectory();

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

private void excludeSymbolicBaseDirectory() throws IOException {
    if (basedir != null
            && !followSymlinks
            && SYMLINK_UTILS.isSymbolicLink(basedir)) {
        notFollowedSymlinks.add(basedir.getAbsolutePath());
        basedir = null;
    }
}

private void failScan(String message) {
    illegal = new IllegalStateException(message);
    throw illegal;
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