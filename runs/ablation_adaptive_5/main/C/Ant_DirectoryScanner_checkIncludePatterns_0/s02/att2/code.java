private void checkIncludePatterns() {
    ensureNonPatternSetsReady();

    Map roots = collectIncludeRoots();
    if (basedir != null && roots.containsKey(TokenizedPath.EMPTY_PATH)) {
        scandir(basedir, "", true);
        return;
    }

    File canonicalBase = getCanonicalBase();
    for (Iterator iterator = roots.entrySet().iterator();
         iterator.hasNext();) {
        scanIncludeRoot((Map.Entry) iterator.next(), canonicalBase);
    }
}

private Map collectIncludeRoots() {
    Map roots = new HashMap();

    for (int i = 0; i < includePatterns.length; i++) {
        addIncludeRoot(roots, includePatterns[i].rtrimWildcardTokens(),
                       includePatterns[i].toString());
    }

    for (Iterator iterator = includeNonPatterns.entrySet().iterator();
         iterator.hasNext();) {
        Map.Entry entry = (Map.Entry) iterator.next();
        addIncludeRoot(roots, (TokenizedPath) entry.getValue(),
                       (String) entry.getKey());
    }

    return roots;
}

private void addIncludeRoot(Map roots, TokenizedPath path, String pattern) {
    if (!shouldSkipPattern(pattern)) {
        roots.put(path, pattern);
    }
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

private void scanIncludeRoot(Map.Entry entry, File canonicalBase) {
    IncludeRoot root = new IncludeRoot(
        (TokenizedPath) entry.getKey(),
        (String) entry.getValue());

    if (!root.isScannable()) {
        return;
    }

    resolveIncludeRoot(root, canonicalBase);
    if (!root.exists() || skipSymlink(root)) {
        return;
    }

    if (root.file.isDirectory()) {
        scanIncludeDirectory(root);
    } else if (root.matchesPattern(isCaseSensitive())) {
        accountForIncludedFile(root.path, root.file);
    }
}

private void resolveIncludeRoot(IncludeRoot root, File canonicalBase) {
    root.file = new File(basedir, root.element);

    if (root.file.exists()) {
        resolveExactIncludeRoot(root, canonicalBase);
    }

    if (!root.exists() && !isCaseSensitive()) {
        resolveCaseInsensitiveIncludeRoot(root);
    }
}

private void resolveExactIncludeRoot(IncludeRoot root, File canonicalBase) {
    try {
        String actualPath = getCanonicalPath(root.file, canonicalBase);
        if (actualPath.equals(root.element) && !ON_VMS) {
            return;
        }

        root.file = root.path.findFile(basedir, true);
        if (root.file != null && basedir != null) {
            root.updatePath(FILE_UTILS.removeLeadingPath(basedir, root.file));
        }
    } catch (IOException ex) {
        throw new BuildException(ex);
    }
}

private String getCanonicalPath(File file, File canonicalBase)
    throws IOException {
    if (basedir == null) {
        return file.getCanonicalPath();
    }

    return FILE_UTILS.removeLeadingPath(canonicalBase,
                                        file.getCanonicalFile());
}

private void resolveCaseInsensitiveIncludeRoot(IncludeRoot root) {
    File file = root.path.findFile(basedir, false);
    if (file == null || !file.exists()) {
        return;
    }

    String actualPath;
    if (basedir == null) {
        actualPath = file.getAbsolutePath();
    } else {
        actualPath = FILE_UTILS.removeLeadingPath(basedir, file);
    }

    root.file = file;
    root.updatePath(actualPath);
}

private boolean skipSymlink(IncludeRoot root) {
    if (followSymlinks || !root.path.isSymlink(basedir)) {
        return false;
    }

    if (!isExcluded(root.path)) {
        notFollowedSymlinks.add(root.file.getAbsolutePath());
    }
    return true;
}

private void scanIncludeDirectory(IncludeRoot root) {
    if (root.element.length() > 0 && isIncluded(root.path)) {
        accountForIncludedDir(root.path, root.file, true);
    } else {
        scandir(root.file, root.path, true);
    }
}

private class IncludeRoot {
    private TokenizedPath path;
    private final String pattern;
    private String element;
    private File file;

    private IncludeRoot(TokenizedPath path, String pattern) {
        this.path = path;
        this.pattern = pattern;
        this.element = path.toString();
    }

    private boolean isScannable() {
        return basedir != null || FileUtils.isAbsolutePath(element);
    }

    private boolean exists() {
        return file != null && file.exists();
    }

    private void updatePath(String actualPath) {
        element = actualPath;
        if (!path.toString().equals(actualPath)) {
            path = new TokenizedPath(actualPath);
        }
    }

    private boolean matchesPattern(boolean caseSensitive) {
        if (caseSensitive) {
            return pattern.equals(element);
        }
        return pattern.equalsIgnoreCase(element);
    }
}