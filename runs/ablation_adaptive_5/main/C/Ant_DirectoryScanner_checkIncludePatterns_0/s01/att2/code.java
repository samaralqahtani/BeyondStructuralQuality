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
        addIncludePatternRoot(roots, includePatterns[i]);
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

private void addIncludePatternRoot(Map roots, TokenizedPattern pattern) {
    String patternText = pattern.toString();
    if (!shouldSkipPattern(patternText)) {
        roots.put(pattern.rtrimWildcardTokens(), patternText);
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

private void processIncludeRoot(Map.Entry entry, File canonicalBase) {
    TokenizedPath path = (TokenizedPath) entry.getKey();
    String pathName = path.toString();

    if (basedir == null && !FileUtils.isAbsolutePath(pathName)) {
        return;
    }

    File file = new File(basedir, pathName);
    if (file.exists()) {
        file = resolveExactCase(path, pathName, file, canonicalBase);
        if (file != null && basedir != null) {
            pathName = FILE_UTILS.removeLeadingPath(basedir, file);
            path = updatePath(path, pathName);
        }
    }

    if ((file == null || !file.exists()) && !isCaseSensitive()) {
        file = path.findFile(basedir, false);
        if (file != null && file.exists()) {
            pathName = getResolvedPath(file);
            path = new TokenizedPath(pathName);
        }
    }

    if (file != null && file.exists()) {
        processResolvedIncludeRoot(path, pathName, file,
                                   (String) entry.getValue());
    }
}

private File resolveExactCase(TokenizedPath path, String pathName,
                              File file, File canonicalBase) {
    try {
        String actualPath = basedir == null
            ? file.getCanonicalPath()
            : FILE_UTILS.removeLeadingPath(canonicalBase,
                                           file.getCanonicalFile());

        if (actualPath.equals(pathName) && !ON_VMS) {
            return file;
        }
        return path.findFile(basedir, true);
    } catch (IOException ex) {
        throw new BuildException(ex);
    }
}

private TokenizedPath updatePath(TokenizedPath path, String pathName) {
    if (path.toString().equals(pathName)) {
        return path;
    }
    return new TokenizedPath(pathName);
}

private String getResolvedPath(File file) {
    if (basedir == null) {
        return file.getAbsolutePath();
    }
    return FILE_UTILS.removeLeadingPath(basedir, file);
}

private void processResolvedIncludeRoot(TokenizedPath path, String pathName,
                                        File file, String originalPattern) {
    if (isUnfollowedSymlink(path, file)) {
        return;
    }

    if (file.isDirectory()) {
        processIncludeDirectory(path, pathName, file);
    } else if (matchesOriginalPattern(originalPattern, pathName)) {
        accountForIncludedFile(path, file);
    }
}

private boolean isUnfollowedSymlink(TokenizedPath path, File file) {
    if (followSymlinks || !path.isSymlink(basedir)) {
        return false;
    }

    if (!isExcluded(path)) {
        notFollowedSymlinks.add(file.getAbsolutePath());
    }
    return true;
}

private void processIncludeDirectory(TokenizedPath path, String pathName,
                                     File directory) {
    if (pathName.length() > 0 && isIncluded(path)) {
        accountForIncludedDir(path, directory, true);
    } else {
        scandir(directory, path, true);
    }
}

private boolean matchesOriginalPattern(String pattern, String pathName) {
    if (isCaseSensitive()) {
        return pattern.equals(pathName);
    }
    return pattern.equalsIgnoreCase(pathName);
}