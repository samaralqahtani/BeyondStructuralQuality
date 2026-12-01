private void checkIncludePatterns() {
    ensureNonPatternSetsReady();
    Map<TokenizedPath, String> newRoots = collectIncludePatterns();

    if (shouldScanEntireBaseDir(newRoots)) {
        scandir(basedir, "", true);
    } else {
        scanMatchingDirectories(newRoots);
    }
}

private Map<TokenizedPath, String> collectIncludePatterns() {
    Map<TokenizedPath, String> newRoots = new HashMap<>();

    for (String pattern : includePatterns) {
        if (!shouldSkipPattern(pattern)) {
            newRoots.put(new TokenizedPath(pattern).rtrimWildcardTokens(), pattern);
        }
    }

    for (Map.Entry<String, TokenizedPath> entry : includeNonPatterns.entrySet()) {
        String pattern = entry.getKey();
        if (!shouldSkipPattern(pattern)) {
            newRoots.put(entry.getValue(), pattern);
        }
    }

    return newRoots;
}

private boolean shouldScanEntireBaseDir(Map<TokenizedPath, String> newRoots) {
    return newRoots.containsKey(TokenizedPath.EMPTY_PATH) && basedir != null;
}

private void scanMatchingDirectories(Map<TokenizedPath, String> newRoots) {
    File canonicalBaseDir = getCanonicalBaseDir();

    for (Map.Entry<TokenizedPath, String> entry : newRoots.entrySet()) {
        TokenizedPath currentPath = entry.getKey();
        String currentElement = currentPath.toString();

        if (shouldSkipAbsolutePathCheck(currentElement)) {
            continue;
        }

        File file = resolveFile(currentPath, currentElement, canonicalBaseDir);

        if (file != null && file.exists()) {
            processFileOrDirectory(file, currentPath, currentElement, entry.getValue());
        }
    }
}

private File getCanonicalBaseDir() {
    if (basedir == null) {
        return null;
    }
    try {
        return basedir.getCanonicalFile();
    } catch (IOException ex) {
        throw new BuildException(ex);
    }
}

private boolean shouldSkipAbsolutePathCheck(String currentElement) {
    return basedir == null && !FileUtils.isAbsolutePath(currentElement);
}

private File resolveFile(TokenizedPath currentPath, String currentElement, File canonicalBaseDir) {
    File file = new File(basedir, currentElement);

    if (file.exists()) {
        file = resolveCaseSensitiveFile(file, currentPath, currentElement, canonicalBaseDir);
    } else if (!isCaseSensitive()) {
        file = resolveCaseInsensitiveFile(currentPath);
    }

    return file;
}

private File resolveCaseSensitiveFile(File file, TokenizedPath currentPath, String currentElement, File canonicalBaseDir) {
    try {
        String resolvedPath = (basedir == null)
                ? file.getCanonicalPath()
                : FILE_UTILS.removeLeadingPath(canonicalBaseDir, file.getCanonicalFile());

        if (!resolvedPath.equals(currentElement) || ON_VMS) {
            file = currentPath.findFile(basedir, true);
            if (file != null && basedir != null) {
                String updatedElement = FILE_UTILS.removeLeadingPath(basedir, file);
                if (!currentPath.toString().equals(updatedElement)) {
                    currentPath = new TokenizedPath(updatedElement);
                }
            }
        }
    } catch (IOException ex) {
        throw new BuildException(ex);
    }
    return file;
}

private File resolveCaseInsensitiveFile(TokenizedPath currentPath) {
    File file = currentPath.findFile(basedir, false);
    if (file != null && file.exists()) {
        String updatedElement = (basedir == null)
                ? file.getAbsolutePath()
                : FILE_UTILS.removeLeadingPath(basedir, file);
        currentPath = new TokenizedPath(updatedElement);
    }
    return file;
}

private void processFileOrDirectory(File file, TokenizedPath currentPath, String currentElement, String originalPattern) {
    if (!followSymlinks && currentPath.isSymlink(basedir)) {
        handleSymlink(currentPath, file);
        return;
    }

    if (file.isDirectory()) {
        processDirectory(file, currentPath, currentElement);
    } else {
        processFile(file, currentPath, currentElement, originalPattern);
    }
}

private void handleSymlink(TokenizedPath currentPath, File file) {
    if (!isExcluded(currentPath)) {
        notFollowedSymlinks.add(file.getAbsolutePath());
    }
}

private void processDirectory(File directory, TokenizedPath currentPath, String currentElement) {
    if (isIncluded(currentPath) && !currentElement.isEmpty()) {
        accountForIncludedDir(currentPath, directory, true);
    } else {
        scandir(directory, currentPath, true);
    }
}

private void processFile(File file, TokenizedPath currentPath, String currentElement, String originalPattern) {
    boolean included = isCaseSensitive()
            ? originalPattern.equals(currentElement)
            : originalPattern.equalsIgnoreCase(currentElement);

    if (included) {
        accountForIncludedFile(currentPath, file);
    }
}