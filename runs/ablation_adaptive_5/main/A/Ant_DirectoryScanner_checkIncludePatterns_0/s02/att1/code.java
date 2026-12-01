private void checkIncludePatterns() {
    ensureNonPatternSetsReady();

    Map<TokenizedPath, String> roots = collectIncludeRoots();
    if (roots.containsKey(TokenizedPath.EMPTY_PATH) && basedir != null) {
        scandir(basedir, "", true);
        return;
    }

    File canonicalBase = getCanonicalBase();
    for (Map.Entry<TokenizedPath, String> entry : roots.entrySet()) {
        scanIncludeRoot(entry.getKey(), entry.getValue(), canonicalBase);
    }
}

private Map<TokenizedPath, String> collectIncludeRoots() {
    Map<TokenizedPath, String> roots = new HashMap<TokenizedPath, String>();

    for (int i = 0; i < includePatterns.length; i++) {
        String pattern = includePatterns[i].toString();
        addIncludeRoot(roots, includePatterns[i].rtrimWildcardTokens(), pattern);
    }

    for (Object object : includeNonPatterns.entrySet()) {
        Map.Entry entry = (Map.Entry) object;
        addIncludeRoot(
            roots,
            (TokenizedPath) entry.getValue(),
            (String) entry.getKey()
        );
    }

    return roots;
}

private void addIncludeRoot(Map<TokenizedPath, String> roots,
                            TokenizedPath path,
                            String pattern) {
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

private void scanIncludeRoot(TokenizedPath path,
                             String originalPattern,
                             File canonicalBase) {
    String element = path.toString();
    if (basedir == null && !FileUtils.isAbsolutePath(element)) {
        return;
    }

    ResolvedPath resolved = resolvePath(path, element, canonicalBase);
    if (!resolved.exists()) {
        return;
    }

    if (shouldIgnoreSymlink(resolved)) {
        return;
    }

    if (resolved.file.isDirectory()) {
        processDirectory(resolved);
    } else {
        processFile(resolved, originalPattern);
    }
}

private ResolvedPath resolvePath(TokenizedPath path,
                                 String element,
                                 File canonicalBase) {
    ResolvedPath resolved = new ResolvedPath(
        path,
        element,
        new File(basedir, element)
    );

    verifyPathCase(resolved, canonicalBase);
    findCaseInsensitivePath(resolved);

    return resolved;
}

private void verifyPathCase(ResolvedPath resolved, File canonicalBase) {
    if (!resolved.exists()) {
        return;
    }

    try {
        String actualPath = basedir == null
            ? resolved.file.getCanonicalPath()
            : FILE_UTILS.removeLeadingPath(
                canonicalBase,
                resolved.file.getCanonicalFile()
            );

        if (actualPath.equals(resolved.element) && !ON_VMS) {
            return;
        }

        File actualFile = resolved.path.findFile(basedir, true);
        resolved.file = actualFile;

        if (actualFile != null && basedir != null) {
            resolved.updatePath(
                FILE_UTILS.removeLeadingPath(basedir, actualFile)
            );
        }
    } catch (IOException ex) {
        throw new BuildException(ex);
    }
}

private void findCaseInsensitivePath(ResolvedPath resolved) {
    if (resolved.exists() || isCaseSensitive()) {
        return;
    }

    File actualFile = resolved.path.findFile(basedir, false);
    if (actualFile == null || !actualFile.exists()) {
        return;
    }

    String actualPath = basedir == null
        ? actualFile.getAbsolutePath()
        : FILE_UTILS.removeLeadingPath(basedir, actualFile);

    resolved.file = actualFile;
    resolved.element = actualPath;
    resolved.path = new TokenizedPath(actualPath);
}

private boolean shouldIgnoreSymlink(ResolvedPath resolved) {
    if (followSymlinks || !resolved.path.isSymlink(basedir)) {
        return false;
    }

    if (!isExcluded(resolved.path)) {
        notFollowedSymlinks.add(resolved.file.getAbsolutePath());
    }
    return true;
}

private void processDirectory(ResolvedPath resolved) {
    if (resolved.element.length() > 0 && isIncluded(resolved.path)) {
        accountForIncludedDir(resolved.path, resolved.file, true);
    } else {
        scandir(resolved.file, resolved.path, true);
    }
}

private void processFile(ResolvedPath resolved, String originalPattern) {
    boolean included = isCaseSensitive()
        ? originalPattern.equals(resolved.element)
        : originalPattern.equalsIgnoreCase(resolved.element);

    if (included) {
        accountForIncludedFile(resolved.path, resolved.file);
    }
}

private static final class ResolvedPath {
    private TokenizedPath path;
    private String element;
    private File file;

    private ResolvedPath(TokenizedPath path, String element, File file) {
        this.path = path;
        this.element = element;
        this.file = file;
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
}