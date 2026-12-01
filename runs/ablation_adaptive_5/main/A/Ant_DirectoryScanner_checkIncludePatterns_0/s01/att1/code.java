private void checkIncludePatterns() {
    ensureNonPatternSetsReady();

    Map<TokenizedPath, String> scanRoots = collectIncludeScanRoots();
    if (scanRoots.containsKey(TokenizedPath.EMPTY_PATH) && basedir != null) {
        scandir(basedir, "", true);
        return;
    }

    File canonicalBase = getCanonicalBaseDirectory();
    for (Map.Entry<TokenizedPath, String> entry : scanRoots.entrySet()) {
        scanIncludeRoot(entry.getKey(), entry.getValue(), canonicalBase);
    }
}

private Map<TokenizedPath, String> collectIncludeScanRoots() {
    Map<TokenizedPath, String> scanRoots =
        new HashMap<TokenizedPath, String>();

    for (int i = 0; i < includePatterns.length; i++) {
        String pattern = includePatterns[i].toString();
        if (!shouldSkipPattern(pattern)) {
            scanRoots.put(includePatterns[i].rtrimWildcardTokens(), pattern);
        }
    }

    for (Object item : includeNonPatterns.entrySet()) {
        Map.Entry entry = (Map.Entry) item;
        String pattern = (String) entry.getKey();
        if (!shouldSkipPattern(pattern)) {
            scanRoots.put((TokenizedPath) entry.getValue(), pattern);
        }
    }

    return scanRoots;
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

private void scanIncludeRoot(TokenizedPath path,
                             String originalPattern,
                             File canonicalBase) {
    String pathElement = path.toString();
    if (basedir == null && !FileUtils.isAbsolutePath(pathElement)) {
        return;
    }

    IncludeRoot root = resolveIncludeRoot(path, pathElement, canonicalBase);
    if (!root.exists()) {
        return;
    }

    if (shouldIgnoreSymlink(root)) {
        return;
    }

    if (root.file.isDirectory()) {
        scanIncludeDirectory(root);
    } else if (matchesOriginalPattern(originalPattern, root.pathElement)) {
        accountForIncludedFile(root.path, root.file);
    }
}

private IncludeRoot resolveIncludeRoot(TokenizedPath path,
                                       String pathElement,
                                       File canonicalBase) {
    IncludeRoot root =
        new IncludeRoot(path, pathElement, new File(basedir, pathElement));

    if (root.file.exists()) {
        correctPathCaseFromFileSystem(root, canonicalBase);
    }

    if (!root.exists() && !isCaseSensitive()) {
        correctCaseInsensitivePath(root);
    }

    return root;
}

private void correctPathCaseFromFileSystem(IncludeRoot root,
                                           File canonicalBase) {
    try {
        String actualPath = basedir == null
            ? root.file.getCanonicalPath()
            : FILE_UTILS.removeLeadingPath(
                canonicalBase, root.file.getCanonicalFile());

        if (actualPath.equals(root.pathElement) && !ON_VMS) {
            return;
        }

        root.file = root.path.findFile(basedir, true);
        if (root.file != null && basedir != null) {
            root.pathElement =
                FILE_UTILS.removeLeadingPath(basedir, root.file);
            if (!root.path.toString().equals(root.pathElement)) {
                root.path = new TokenizedPath(root.pathElement);
            }
        }
    } catch (IOException ex) {
        throw new BuildException(ex);
    }
}

private void correctCaseInsensitivePath(IncludeRoot root) {
    File matchedFile = root.path.findFile(basedir, false);
    if (matchedFile == null || !matchedFile.exists()) {
        return;
    }

    root.file = matchedFile;
    root.pathElement = basedir == null
        ? matchedFile.getAbsolutePath()
        : FILE_UTILS.removeLeadingPath(basedir, matchedFile);
    root.path = new TokenizedPath(root.pathElement);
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

private void scanIncludeDirectory(IncludeRoot root) {
    if (root.pathElement.length() > 0 && isIncluded(root.path)) {
        accountForIncludedDir(root.path, root.file, true);
    } else {
        scandir(root.file, root.path, true);
    }
}

private boolean matchesOriginalPattern(String pattern, String pathElement) {
    return isCaseSensitive()
        ? pattern.equals(pathElement)
        : pattern.equalsIgnoreCase(pathElement);
}

private static final class IncludeRoot {
    private TokenizedPath path;
    private String pathElement;
    private File file;

    private IncludeRoot(TokenizedPath path, String pathElement, File file) {
        this.path = path;
        this.pathElement = pathElement;
        this.file = file;
    }

    private boolean exists() {
        return file != null && file.exists();
    }
}