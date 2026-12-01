private void checkIncludePatterns() {
    Map<String, String> scanRoots = createScanRoots();
    AntFTPFile baseFile = createBaseFile();

    rootPath = baseFile.getAbsolutePath();

    if (scanRoots.containsKey("")) {
        scandir(rootPath, "", true);
        return;
    }

    for (Map.Entry<String, String> scanRoot : scanRoots.entrySet()) {
        processScanRoot(baseFile, scanRoot.getKey(), scanRoot.getValue());
    }
}

private Map<String, String> createScanRoots() {
    Map<String, String> scanRoots = new HashMap<>();

    for (String include : includes) {
        String root = SelectorUtils.rtrimWildcardTokens(include);
        scanRoots.put(root, include);
    }

    return scanRoots;
}

private AntFTPFile createBaseFile() {
    if (remotedir == null) {
        try {
            remotedir = ftp.printWorkingDirectory();
        } catch (IOException e) {
            throw new BuildException(
                "could not read current ftp directory",
                getLocation()
            );
        }
    }

    return new AntFTPRootFile(ftp, remotedir);
}

private void processScanRoot(AntFTPFile baseFile,
                             String scanRoot,
                             String originalPattern) {
    AntFTPFile file = new AntFTPFile(baseFile, scanRoot);
    ResolvedRemotePath resolvedPath = resolveRemotePath(file);

    if (resolvedPath == null
        || (!isFollowSymlinks() && resolvedPath.traversesSymlinks)) {
        return;
    }

    String relativePath = normalizeRemotePath(resolvedPath.path);

    if (file.isDirectory()) {
        processDirectory(file, relativePath);
    } else {
        processFile(relativePath, originalPattern);
    }
}

private ResolvedRemotePath resolveRemotePath(AntFTPFile file) {
    if (!file.exists()) {
        return null;
    }

    forceRemoteSensitivityCheck();

    if (remoteSensitivityChecked
        && remoteSystemCaseSensitive
        && isFollowSymlinks()) {
        return new ResolvedRemotePath(file.getFastRelativePath(), false);
    }

    try {
        return new ResolvedRemotePath(
            file.getRelativePath(),
            file.isTraverseSymlinks()
        );
    } catch (IOException e) {
        throw new BuildException(e, getLocation());
    } catch (BuildException e) {
        return null;
    }
}

private String normalizeRemotePath(String path) {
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

private void processFile(String relativePath, String originalPattern) {
    boolean matches = isCaseSensitive
        ? originalPattern.equals(relativePath)
        : originalPattern.equalsIgnoreCase(relativePath);

    if (matches) {
        accountForIncludedFile(relativePath);
    }
}

private static final class ResolvedRemotePath {
    private final String path;
    private final boolean traversesSymlinks;

    private ResolvedRemotePath(String path, boolean traversesSymlinks) {
        this.path = path;
        this.traversesSymlinks = traversesSymlinks;
    }
}