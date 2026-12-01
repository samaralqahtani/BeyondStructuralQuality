private void checkIncludePatterns() {
    Map<String, String> roots = collectIncludeRoots();
    AntFTPFile baseFile = createBaseFile();

    if (roots.containsKey("")) {
        scandir(rootPath, "", true);
        return;
    }

    for (Map.Entry<String, String> root : roots.entrySet()) {
        processIncludeRoot(baseFile, root.getKey(), root.getValue());
    }
}

private Map<String, String> collectIncludeRoots() {
    Map<String, String> roots = new HashMap<String, String>();

    for (String include : includes) {
        roots.put(SelectorUtils.rtrimWildcardTokens(include), include);
    }

    return roots;
}

private AntFTPFile createBaseFile() {
    if (remotedir == null) {
        remotedir = readWorkingDirectory();
    }

    AntFTPFile baseFile = new AntFTPRootFile(ftp, remotedir);
    rootPath = baseFile.getAbsolutePath();
    return baseFile;
}

private String readWorkingDirectory() {
    try {
        return ftp.printWorkingDirectory();
    } catch (IOException e) {
        throw new BuildException(
            "could not read current ftp directory",
            getLocation()
        );
    }
}

private void processIncludeRoot(AntFTPFile baseFile,
                                String includeRoot,
                                String originalPattern) {
    AntFTPFile file = new AntFTPFile(baseFile, includeRoot);

    if (!file.exists()) {
        return;
    }

    ResolvedPath resolvedPath = resolvePath(file);
    if (resolvedPath == null || shouldSkipSymlink(resolvedPath)) {
        return;
    }

    String relativePath = normalizePath(resolvedPath.path);

    if (file.isDirectory()) {
        processDirectory(file, relativePath);
    } else if (matchesOriginalPattern(originalPattern, relativePath)) {
        accountForIncludedFile(relativePath);
    }
}

private ResolvedPath resolvePath(AntFTPFile file) {
    forceRemoteSensitivityCheck();

    if (canUseFastRelativePath()) {
        return new ResolvedPath(file.getFastRelativePath(), false);
    }

    try {
        return new ResolvedPath(
            file.getRelativePath(),
            file.isTraverseSymlinks()
        );
    } catch (IOException e) {
        throw new BuildException(e, getLocation());
    } catch (BuildException e) {
        return null;
    }
}

private boolean canUseFastRelativePath() {
    return remoteSensitivityChecked
        && remoteSystemCaseSensitive
        && isFollowSymlinks();
}

private boolean shouldSkipSymlink(ResolvedPath resolvedPath) {
    return !isFollowSymlinks() && resolvedPath.traversesSymlinks;
}

private String normalizePath(String path) {
    return path.replace(
        remoteFileSep.charAt(0),
        File.separatorChar
    );
}

private void processDirectory(AntFTPFile directory, String relativePath) {
    if (!relativePath.isEmpty() && isIncluded(relativePath)) {
        accountForIncludedDir(relativePath, directory, true);
        return;
    }

    scandir(
        directory.getAbsolutePath(),
        appendFileSeparator(relativePath),
        true
    );
}

private String appendFileSeparator(String path) {
    if (path.isEmpty() || path.charAt(path.length() - 1) == File.separatorChar) {
        return path;
    }

    return path + File.separatorChar;
}

private boolean matchesOriginalPattern(String pattern, String path) {
    return isCaseSensitive
        ? pattern.equals(path)
        : pattern.equalsIgnoreCase(path);
}

private static final class ResolvedPath {
    private final String path;
    private final boolean traversesSymlinks;

    private ResolvedPath(String path, boolean traversesSymlinks) {
        this.path = path;
        this.traversesSymlinks = traversesSymlinks;
    }
}