public void scan() throws IllegalStateException {
    synchronized (scanLock) {
        if (scanning) {
            while (scanning) {
                try {
                    scanLock.wait();
                } catch (InterruptedException e) {
                    continue;
                }
            }
            if (illegal != null) {
                throw illegal;
            }
            return;
        }
        scanning = true;
    }
    
    File savedBase = basedir;
    try {
        scanInternal();
    } catch (IOException ex) {
        throw new IllegalStateException(ex.getMessage());
    } finally {
        basedir = savedBase;
        synchronized (scanLock) {
            scanning = false;
            scanLock.notifyAll();
        }
    }
}

private void scanInternal() throws IOException {
    synchronized (this) {
        illegal = null;
        clearResults();

        // set in/excludes to reasonable defaults if needed:
        boolean nullIncludes = (includes == null);
        if (nullIncludes) {
            includes = new String[] {SelectorUtils.DEEP_TREE_MATCH};
        }
        boolean nullExcludes = (excludes == null);
        if (nullExcludes) {
            excludes = new String[0];
        }

        if (basedir != null && !followSymlinks
            && SYMLINK_UTILS.isSymbolicLink(basedir)) {
            notFollowedSymlinks.add(basedir.getAbsolutePath());
            basedir = null;
        }

        if (basedir == null) {
            // if no basedir and no includes, nothing to do:
            if (nullIncludes) {
                restorePatterns(nullIncludes, nullExcludes);
                return;
            }
        } else {
            if (!basedir.exists()) {
                if (errorOnMissingDir) {
                    illegal = new IllegalStateException("basedir "
                                                        + basedir
                                                        + DOES_NOT_EXIST_POSTFIX);
                } else {
                    // Nothing to do - basedir does not exist
                    restorePatterns(nullIncludes, nullExcludes);
                    return;
                }
            } else if (!basedir.isDirectory()) {
                illegal = new IllegalStateException("basedir "
                                                    + basedir
                                                    + " is not a"
                                                    + " directory.");
            }
            if (illegal != null) {
                throw illegal;
            }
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
        checkIncludePatterns();
        clearCaches();
        restorePatterns(nullIncludes, nullExcludes);
    }
}

private void restorePatterns(boolean nullIncludes, boolean nullExcludes) {
    includes = nullIncludes ? null : includes;
    excludes = nullExcludes ? null : excludes;
}