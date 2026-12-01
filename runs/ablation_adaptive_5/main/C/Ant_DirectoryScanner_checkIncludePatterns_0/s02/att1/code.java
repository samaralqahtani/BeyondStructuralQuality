private void checkIncludePatterns() {
    ensureNonPatternSetsReady();

    Map roots = collectIncludeRoots();
    if (roots.containsKey(TokenizedPath.EMPTY_PATH) && basedir != null) {
        scandir(basedir, "", true);
        return;
    }

    File canonicalBase = getCanonicalBase();
    for (Iterator iterator = roots.entrySet().iterator();
         iterator.hasNext();) {
        processIncludeRoot((Map.Entry) iterator.next(), canonicalBase);
    }
}

private Map collectIncludeRoots() {
    Map roots = new HashMap();

    for (int i = 0; i < includePatterns.length; i++) {
        String pattern = includePatterns[i].toString();
        if (!shouldSkipPattern(pattern)) {
            roots.put(includePatterns[i].rtrimWildcardTokens(), pattern);
        }
    }

    for (Iterator iterator = includeNonPatterns.entrySet().iterator();
         iterator.hasNext();) {
        Map.Entry entry = (Map.Entry) iterator.next();
        String pattern = (String) entry.getKey();
        if (!shouldSkipPattern(pattern)) {
            roots.put((TokenizedPath) entry.getValue(), pattern);
        }
    }

    return roots;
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
    TokenizedPath path = (TokenizedPath) entry.getKey();
    String element = path.toString();

    if (basedir == null && !FileUtils.isAbsolutePath(element)) {
        return;
    }

    IncludeRoot root = resolveIncludeRoot(path, element, canonicalBase);
    if (!root.exists()) {
        return;
    }

    if (shouldNotFollow(root)) {
        return;
    }

    if (root.file.isDirectory()) {
        processIncludedDirectory(root);
    } else {
        processIncludedFile(root, (String) entry.getValue());
    }
}

private IncludeRoot resolveIncludeRoot(TokenizedPath path, String element,
                                       File canonicalBase) {
    IncludeRoot root = new IncludeRoot(path, element,
                                       new File(basedir, element));

    if (root.file.exists()) {
        resolveCanonicalRoot(root, canonicalBase);
    }

    if (!root.exists() && !isCaseSensitive()) {
        resolveCaseInsensitiveRoot(root);
    }

    return root;
}

private void resolveCanonicalRoot(IncludeRoot root, File canonicalBase) {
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
    return FILE_UTILS.removeLeadingPath(canonicalBase,
                                        file.getCanonicalFile());
}

private void resolveCaseInsensitiveRoot(IncludeRoot root) {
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

private boolean shouldNotFollow(IncludeRoot root) {
    if (followSymlinks || !root.path.isSymlink(basedir)) {
        return false;
    }

    if (!isExcluded(root.path)) {
        notFollowedSymlinks.add(root.file.getAbsolutePath());
    }
    return true;
}

private void processIncludedDirectory(IncludeRoot root) {
    if (root.element.length() > 0 && isIncluded(root.path)) {
        accountForIncludedDir(root.path, root.file, true);
    } else {
        scandir(root.file, root.path, true);
    }
}

private void processIncludedFile(IncludeRoot root, String originalPattern) {
    boolean included = isCaseSensitive()
        ? originalPattern.equals(root.element)
        : originalPattern.equalsIgnoreCase(root.element);

    if (included) {
        accountForIncludedFile(root.path, root.file);
    }
}

private static class IncludeRoot {
    private TokenizedPath path;
    private String element;
    private File file;

    IncludeRoot(TokenizedPath path, String element, File file) {
        this.path = path;
        this.element = element;
        this.file = file;
    }

    boolean exists() {
        return file != null && file.exists();
    }
}