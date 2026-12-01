private void checkIncludePatterns() {
    ensureNonPatternSetsReady();

    Map roots = createIncludeRoots();
    if (basedir != null && roots.containsKey(TokenizedPath.EMPTY_PATH)) {
        scandir(basedir, "", true);
        return;
    }

    File canonicalBase = getCanonicalBaseDirectory();
    for (Iterator iterator = roots.entrySet().iterator();
         iterator.hasNext();) {
        processIncludeRoot((Map.Entry) iterator.next(), canonicalBase);
    }
}

private Map createIncludeRoots() {
    Map roots = new HashMap();

    for (int i = 0; i < includePatterns.length; i++) {
        TokenizedPattern pattern = includePatterns[i];
        addIncludeRoot(roots, pattern.rtrimWildcardTokens(),
                       pattern.toString());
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

private File getCanonicalBaseDirectory() {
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
    TokenizedPath path = (TokenizedPath) entry.getKey();
    String element = path.toString();

    if (basedir == null && !FileUtils.isAbsolutePath(element)) {
        return;
    }

    IncludeRoot root = resolveIncludeRoot(path, element, canonicalBase);
    if (!root.exists() || shouldIgnoreSymlink(root)) {
        return;
    }

    if (root.file.isDirectory()) {
        processIncludeDirectory(root);
    } else {
        processIncludeFile(root, (String) entry.getValue());
    }
}

private IncludeRoot resolveIncludeRoot(TokenizedPath path, String element,
                                       File canonicalBase) {
    IncludeRoot root = new IncludeRoot(path, element,
                                       new File(basedir, element));

    if (root.file.exists()) {
        resolveCanonicalIncludeRoot(root, canonicalBase);
    }

    if (!root.exists() && !isCaseSensitive()) {
        resolveCaseInsensitiveIncludeRoot(root);
    }

    return root;
}

private void resolveCanonicalIncludeRoot(IncludeRoot root,
                                         File canonicalBase) {
    try {
        String actualPath = getIncludeRootCanonicalPath(root.file,
                                                        canonicalBase);
        if (actualPath.equals(root.element) && !ON_VMS) {
            return;
        }

        File actualFile = root.path.findFile(basedir, true);
        root.file = actualFile;
        if (actualFile != null && basedir != null) {
            root.setActualPath(
                FILE_UTILS.removeLeadingPath(basedir, actualFile));
        }
    } catch (IOException ex) {
        throw new BuildException(ex);
    }
}

private String getIncludeRootCanonicalPath(File file, File canonicalBase)
    throws IOException {
    if (basedir == null) {
        return file.getCanonicalPath();
    }

    return FILE_UTILS.removeLeadingPath(canonicalBase,
                                        file.getCanonicalFile());
}

private void resolveCaseInsensitiveIncludeRoot(IncludeRoot root) {
    File actualFile = root.path.findFile(basedir, false);
    if (actualFile == null || !actualFile.exists()) {
        return;
    }

    String actualPath;
    if (basedir == null) {
        actualPath = actualFile.getAbsolutePath();
    } else {
        actualPath = FILE_UTILS.removeLeadingPath(basedir, actualFile);
    }

    root.file = actualFile;
    root.setActualPath(actualPath);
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

private void processIncludeFile(IncludeRoot root, String pattern) {
    boolean included;
    if (isCaseSensitive()) {
        included = pattern.equals(root.element);
    } else {
        included = pattern.equalsIgnoreCase(root.element);
    }

    if (included) {
        accountForIncludedFile(root.path, root.file);
    }
}

private static class IncludeRoot {
    private TokenizedPath path;
    private String element;
    private File file;

    private IncludeRoot(TokenizedPath path, String element, File file) {
        this.path = path;
        this.element = element;
        this.file = file;
    }

    private boolean exists() {
        return file != null && file.exists();
    }

    private void setActualPath(String actualPath) {
        element = actualPath;
        if (!path.toString().equals(actualPath)) {
            path = new TokenizedPath(actualPath);
        }
    }
}