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
        scanIncludeRoot((Map.Entry) iterator.next(), canonicalBase);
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

private void scanIncludeRoot(Map.Entry entry, File canonicalBase) {
    TokenizedPath path = (TokenizedPath) entry.getKey();
    String pathName = path.toString();

    if (basedir == null && !FileUtils.isAbsolutePath(pathName)) {
        return;
    }

    IncludeRoot root = resolveIncludeRoot(path, pathName, canonicalBase);
    if (root.file == null || !root.file.exists()) {
        return;
    }

    if (isUnfollowedSymlink(root)) {
        return;
    }

    if (root.file.isDirectory()) {
        scanIncludeDirectory(root);
    } else {
        includeFileIfMatched(root, (String) entry.getValue());
    }
}

private IncludeRoot resolveIncludeRoot(TokenizedPath path,
                                       String pathName,
                                       File canonicalBase) {
    IncludeRoot root = new IncludeRoot(path, pathName,
                                       new File(basedir, pathName));

    if (root.file.exists()) {
        resolveExactCase(root, canonicalBase);
    }

    if ((root.file == null || !root.file.exists()) && !isCaseSensitive()) {
        resolveCaseInsensitive(root);
    }

    return root;
}

private void resolveExactCase(IncludeRoot root, File canonicalBase) {
    try {
        String actualPath = basedir == null
            ? root.file.getCanonicalPath()
            : FILE_UTILS.removeLeadingPath(canonicalBase,
                                           root.file.getCanonicalFile());

        if (actualPath.equals(root.pathName) && !ON_VMS) {
            return;
        }

        root.file = root.path.findFile(basedir, true);
        if (root.file != null && basedir != null) {
            String actualName =
                FILE_UTILS.removeLeadingPath(basedir, root.file);
            root.updatePath(actualName);
        }
    } catch (IOException ex) {
        throw new BuildException(ex);
    }
}

private void resolveCaseInsensitive(IncludeRoot root) {
    File file = root.path.findFile(basedir, false);
    if (file == null || !file.exists()) {
        return;
    }

    String actualName = basedir == null
        ? file.getAbsolutePath()
        : FILE_UTILS.removeLeadingPath(basedir, file);

    root.file = file;
    root.pathName = actualName;
    root.path = new TokenizedPath(actualName);
}

private boolean isUnfollowedSymlink(IncludeRoot root) {
    if (followSymlinks || !root.path.isSymlink(basedir)) {
        return false;
    }

    if (!isExcluded(root.path)) {
        notFollowedSymlinks.add(root.file.getAbsolutePath());
    }
    return true;
}

private void scanIncludeDirectory(IncludeRoot root) {
    if (root.pathName.length() > 0 && isIncluded(root.path)) {
        accountForIncludedDir(root.path, root.file, true);
    } else {
        scandir(root.file, root.path, true);
    }
}

private void includeFileIfMatched(IncludeRoot root,
                                  String originalPattern) {
    boolean included = isCaseSensitive()
        ? originalPattern.equals(root.pathName)
        : originalPattern.equalsIgnoreCase(root.pathName);

    if (included) {
        accountForIncludedFile(root.path, root.file);
    }
}

private static class IncludeRoot {
    private TokenizedPath path;
    private String pathName;
    private File file;

    private IncludeRoot(TokenizedPath path, String pathName, File file) {
        this.path = path;
        this.pathName = pathName;
        this.file = file;
    }

    private void updatePath(String actualName) {
        if (!path.toString().equals(actualName)) {
            pathName = actualName;
            path = new TokenizedPath(actualName);
        }
    }
}