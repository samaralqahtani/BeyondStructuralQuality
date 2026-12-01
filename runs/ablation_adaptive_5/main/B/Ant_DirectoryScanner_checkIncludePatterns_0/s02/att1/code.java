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
    TokenizedPath currentPath = (TokenizedPath) entry.getKey();
    String currentElement = currentPath.toString();

    if (basedir == null && !FileUtils.isAbsolutePath(currentElement)) {
        return;
    }

    File file = new File(basedir, currentElement);
    Object[] resolved = resolveFile(currentPath, currentElement, file,
                                    canonicalBase);
    currentPath = (TokenizedPath) resolved[0];
    currentElement = (String) resolved[1];
    file = (File) resolved[2];

    if (file == null || !file.exists()) {
        return;
    }

    if (shouldNotFollowSymlink(currentPath, file)) {
        return;
    }

    if (file.isDirectory()) {
        processIncludeDirectory(currentPath, currentElement, file);
    } else {
        processIncludeFile(entry, currentPath, currentElement, file);
    }
}

private Object[] resolveFile(TokenizedPath path, String element, File file,
                             File canonicalBase) {
    if (file.exists()) {
        Object[] canonicalResult =
            resolveCanonicalFile(path, element, file, canonicalBase);
        path = (TokenizedPath) canonicalResult[0];
        element = (String) canonicalResult[1];
        file = (File) canonicalResult[2];
    }

    if ((file == null || !file.exists()) && !isCaseSensitive()) {
        File caseInsensitiveFile = path.findFile(basedir, false);
        if (caseInsensitiveFile != null && caseInsensitiveFile.exists()) {
            element = basedir == null
                ? caseInsensitiveFile.getAbsolutePath()
                : FILE_UTILS.removeLeadingPath(basedir, caseInsensitiveFile);
            file = caseInsensitiveFile;
            path = new TokenizedPath(element);
        }
    }

    return new Object[] {path, element, file};
}

private Object[] resolveCanonicalFile(TokenizedPath path, String element,
                                      File file, File canonicalBase) {
    try {
        String actualPath = basedir == null
            ? file.getCanonicalPath()
            : FILE_UTILS.removeLeadingPath(canonicalBase,
                                           file.getCanonicalFile());

        if (!actualPath.equals(element) || ON_VMS) {
            file = path.findFile(basedir, true);
            if (file != null && basedir != null) {
                String resolvedElement =
                    FILE_UTILS.removeLeadingPath(basedir, file);
                if (!path.toString().equals(resolvedElement)) {
                    path = new TokenizedPath(resolvedElement);
                }
                element = resolvedElement;
            }
        }

        return new Object[] {path, element, file};
    } catch (IOException ex) {
        throw new BuildException(ex);
    }
}

private boolean shouldNotFollowSymlink(TokenizedPath path, File file) {
    if (followSymlinks || !path.isSymlink(basedir)) {
        return false;
    }

    if (!isExcluded(path)) {
        notFollowedSymlinks.add(file.getAbsolutePath());
    }
    return true;
}

private void processIncludeDirectory(TokenizedPath path, String element,
                                     File directory) {
    if (element.length() > 0 && isIncluded(path)) {
        accountForIncludedDir(path, directory, true);
    } else {
        scandir(directory, path, true);
    }
}

private void processIncludeFile(Map.Entry entry, TokenizedPath path,
                                String element, File file) {
    String pattern = (String) entry.getValue();
    boolean included = isCaseSensitive()
        ? pattern.equals(element)
        : pattern.equalsIgnoreCase(element);

    if (included) {
        accountForIncludedFile(path, file);
    }
}