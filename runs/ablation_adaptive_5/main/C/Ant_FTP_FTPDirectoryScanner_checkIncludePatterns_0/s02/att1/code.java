private void checkIncludePatterns() {
    Hashtable roots = createIncludeRoots();
    AntFTPFile baseFTPFile = createBaseFTPFile();

    rootPath = baseFTPFile.getAbsolutePath();

    if (roots.containsKey("")) {
        scandir(rootPath, "", true);
        return;
    }

    scanIncludeRoots(roots, baseFTPFile);
}

private Hashtable createIncludeRoots() {
    Hashtable roots = new Hashtable();

    for (int i = 0; i < includes.length; i++) {
        String root = SelectorUtils.rtrimWildcardTokens(includes[i]);
        roots.put(root, includes[i]);
    }

    return roots;
}

private AntFTPFile createBaseFTPFile() {
    if (remotedir == null) {
        try {
            remotedir = ftp.printWorkingDirectory();
        } catch (IOException e) {
            throw new BuildException(
                "could not read current ftp directory", getLocation());
        }
    }

    return new AntFTPRootFile(ftp, remotedir);
}

private void scanIncludeRoots(Hashtable roots, AntFTPFile baseFTPFile) {
    Enumeration rootNames = roots.keys();

    while (rootNames.hasMoreElements()) {
        String root = (String) rootNames.nextElement();
        String originalPattern = (String) roots.get(root);
        scanIncludeRoot(baseFTPFile, root, originalPattern);
    }
}

private void scanIncludeRoot(AntFTPFile baseFTPFile, String root,
                             String originalPattern) {
    AntFTPFile file = new AntFTPFile(baseFTPFile, root);

    if (!file.exists()) {
        return;
    }

    IncludePath includePath = resolveIncludePath(file);
    if (includePath == null || shouldSkipSymlink(includePath)) {
        return;
    }

    String relativePath = normalizeRemotePath(includePath.path);

    if (file.isDirectory()) {
        processIncludedDirectory(file, relativePath);
    } else if (matchesOriginalPattern(originalPattern, relativePath)) {
        accountForIncludedFile(relativePath);
    }
}

private IncludePath resolveIncludePath(AntFTPFile file) {
    forceRemoteSensitivityCheck();

    if (canUseFastRelativePath()) {
        return new IncludePath(file.getFastRelativePath(), false);
    }

    try {
        return new IncludePath(
            file.getRelativePath(), file.isTraverseSymlinks());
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

private boolean shouldSkipSymlink(IncludePath includePath) {
    return !isFollowSymlinks() && includePath.traversesSymlinks;
}

private String normalizeRemotePath(String path) {
    return path.replace(
        remoteFileSep.charAt(0), File.separatorChar);
}

private void processIncludedDirectory(AntFTPFile directory,
                                      String relativePath) {
    if (relativePath.length() > 0 && isIncluded(relativePath)) {
        accountForIncludedDir(relativePath, directory, true);
        return;
    }

    scandir(
        directory.getAbsolutePath(),
        appendFileSeparator(relativePath),
        true);
}

private String appendFileSeparator(String path) {
    if (path.length() == 0
        || path.charAt(path.length() - 1) == File.separatorChar) {
        return path;
    }

    return path + File.separatorChar;
}

private boolean matchesOriginalPattern(String originalPattern,
                                       String relativePath) {
    if (isCaseSensitive) {
        return originalPattern.equals(relativePath);
    }

    return originalPattern.equalsIgnoreCase(relativePath);
}

private static final class IncludePath {
    private final String path;
    private final boolean traversesSymlinks;

    private IncludePath(String path, boolean traversesSymlinks) {
        this.path = path;
        this.traversesSymlinks = traversesSymlinks;
    }
}