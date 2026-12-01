private void checkIncludePatterns() {
    ensureNonPatternSetsReady();

    Map roots = createIncludeRoots();
    if (shouldScanEverything(roots)) {
        scandir(basedir, "", true);
        return;
    }

    File canonicalBase = getCanonicalBase();
    for (Iterator iterator = roots.entrySet().iterator();
         iterator.hasNext();) {
        processIncludeRoot((Map.Entry) iterator.next(), canonicalBase);
    }
}

private Map createIncludeRoots() {
    Map roots = new HashMap();
    addPatternRoots(roots);
    addNonPatternRoots(roots);
    return roots;
}

private void addPatternRoots(Map roots) {
    for (int i = 0; i < includePatterns.length; i++) {
        String pattern = includePatterns[i].toString();
        if (!shouldSkipPattern(pattern)) {
            roots.put(includePatterns[i].rtrimWildcardTokens(), pattern);
        }
    }
}

private void addNonPatternRoots(Map roots) {
    Iterator iterator = includeNonPatterns.entrySet().iterator();
    while (iterator.hasNext()) {
        Map.Entry entry = (Map.Entry) iterator.next();
        String pattern = (String) entry.getKey();
        if (!shouldSkipPattern(pattern)) {
            roots.put((TokenizedPath) entry.getValue(), pattern);
        }
    }
}

private boolean shouldScanEverything(Map roots) {
    return basedir != null
        && roots.containsKey(TokenizedPath.EMPTY_PATH);
}

private File getCanonicalBase() {
    if (basedir == null) {
        return null;
    }

    try {
        return basedir.getCanonicalFile();
    } catch (IOException ex) {
        throw new BuildException(ex);
    }
}

private void processIncludeRoot(Map.Entry entry, File canonicalBase) {
    IncludeRoot root = new IncludeRoot(
        (TokenizedPath) entry.getKey(),
        (String) entry.getValue());

    if (!isScannableRoot(root.element)) {
        return;
    }

    locateIncludeRoot(root, canonicalBase);
    if (!root.exists()) {
        return;
    }

    if (shouldIgnoreSymlink(root)) {
        return;
    }

    if (root.file.isDirectory()) {
        processIncludeDirectory(root);
    } else {
        processIncludeFile(root);
    }
}

private boolean isScannableRoot(String element) {
    return basedir != null || FileUtils.isAbsolutePath(element);
}

private void locateIncludeRoot(IncludeRoot root, File canonicalBase) {
    root.file = new File(basedir, root.element);

    if (root.file.exists()) {
        correctRootCase(root, canonicalBase);
    }
    if (!root.exists() && !isCaseSensitive()) {
        findRootIgnoringCase(root);
    }
}

private void correctRootCase(IncludeRoot root, File canonicalBase) {
    try {
        String actualPath = getCanonicalRootPath(root.file, canonicalBase);
        if (actualPath.equals(root.element) && !ON_VMS) {
            return;
        }

        root.file = root.path.findFile(basedir, true);
        if (root.file != null && basedir != null) {
            updateRootPath(root,
                FILE_UTILS.removeLeadingPath(basedir, root.file));
        }
    } catch (IOException ex) {
        throw new BuildException(ex);
    }
}

private String getCanonicalRootPath(File file, File canonicalBase)
    throws IOException {
    if (basedir == null) {
        return file.getCanonicalPath();
    }
    return FILE_UTILS.removeLeadingPath(
        canonicalBase, file.getCanonicalFile());
}

private void findRootIgnoringCase(IncludeRoot root) {
    File file = root.path.findFile(basedir, false);
    if (file == null || !file.exists()) {
        return;
    }

    String actualPath = basedir == null
        ? file.getAbsolutePath()
        : FILE_UTILS.removeLeadingPath(basedir, file);

    root.file = file;
    root.element = actualPath;
    root.path = new TokenizedPath(actualPath);
}

private void updateRootPath(IncludeRoot root, String actualPath) {
    root.element = actualPath;
    if (!root.path.toString().equals(actualPath)) {
        root.path = new TokenizedPath(actualPath);
    }
}

private boolean shouldIgnoreSymlink(IncludeRoot root) {
    if (followSymlinks || !root.path.isSymlink(basedir)) {
        return false;
    }

    if (!isExcluded(root.path)) {
        notFollowedSymlinks.add(root.file.getAbsolutePath());
    }
    return true;
}

private void processIncludeDirectory(IncludeRoot root) {
    if (root.element.length() > 0 && isIncluded(root.path)) {
        accountForIncludedDir(root.path, root.file, true);
    } else {
        scandir(root.file, root.path, true);
    }
}

private void processIncludeFile(IncludeRoot root) {
    boolean included = isCaseSensitive()
        ? root.pattern.equals(root.element)
        : root.pattern.equalsIgnoreCase(root.element);

    if (included) {
        accountForIncludedFile(root.path, root.file);
    }
}

private static class IncludeRoot {
    private TokenizedPath path;
    private String element;
    private File file;
    private final String pattern;

    private IncludeRoot(TokenizedPath path, String pattern) {
        this.path = path;
        this.element = path.toString();
        this.pattern = pattern;
    }

    private boolean exists() {
        return file != null && file.exists();
    }
}