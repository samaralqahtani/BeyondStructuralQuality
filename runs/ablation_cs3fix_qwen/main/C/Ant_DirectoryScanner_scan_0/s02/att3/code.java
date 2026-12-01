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
        synchronized (this) {
            illegal = null;
            clearResults();

            // set in/excludes to reasonable defaults if needed:
            boolean nullIncludes = (includes == null);
            includes = nullIncludes 
                ? new String[] {SelectorUtils.DEEP_TREE_MATCH} : includes;
            boolean nullExcludes = (excludes == null);
            excludes = nullExcludes ? new String[0] : excludes;

            if (basedir != null && !followSymlinks
                && SYMLINK_UTILS.isSymbolicLink(basedir)) {
                notFollowedSymlinks.add(basedir.getAbsolutePath());
                basedir = null;
            }

            if (handleNullBasedir(nullIncludes)) {
                return;
            }
            
            if (validateBasedir()) {
                return;
            }
            
            processRootDirectory();
            checkIncludePatterns();
            clearCaches();
            includes = nullIncludes ? null : includes;
            excludes = nullExcludes ? null : excludes;
        }
    } finally {
        basedir = savedBase;
        synchronized (scanLock) {
            scanning = false;
            scanLock.notifyAll();
        }
    }
}

private boolean handleNullBasedir(boolean nullIncludes) {
    if (basedir == null) {
        // if no basedir and no includes, nothing to do:
        if (nullIncludes) {
            return true;
        }
    }
    return false;
}

private boolean validateBasedir() {
    if (basedir != null) {
        if (!basedir.exists()) {
            if (errorOnMissingDir) {
                illegal = new IllegalStateException("basedir "
                                                    + basedir
                                                    + DOES_NOT_EXIST_POSTFIX);
            } else {
                // Nothing to do - basedir does not exist
                return true;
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
    return false;
}

private void processRootDirectory() {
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