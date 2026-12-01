private void checkIncludePatterns() {
    Hashtable roots = createIncludeRoots();
    AntFTPFile baseFTPFile = createBaseFTPFile();

    rootPath = baseFTPFile.getAbsolutePath();

    if (roots.containsKey("")) {
        scandir(rootPath, "", true);
        return;
    }

    Enumeration rootNames = roots.keys();
    while (rootNames.hasMoreElements()) {
        String rootName = (String) rootNames.nextElement();
        String originalPattern = (String) roots.get(rootName);
        processIncludeRoot(baseFTPFile, rootName, originalPattern);
    }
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
        remotedir = getRemoteWorkingDirectory();
    }
    return new AntFTPRootFile(ftp, remotedir);
}

private String getRemoteWorkingDirectory() {
    try {
        return ftp.printWorkingDirectory();
    } catch (IOException e) {
        throw new BuildException("could not read current ftp directory",
                                 getLocation());
    }
}

private void processIncludeRoot(AntFTPFile baseFTPFile,
                                String rootName,
                                String originalPattern) {
    AntFTPFile file = new AntFTPFile(baseFTPFile, rootName);

    if (!file.exists()) {
        return;
    }

    IncludeRootPath rootPathInfo = resolveIncludeRootPath(file);
    if (rootPathInfo == null
        || (!isFollowSymlinks() && rootPathInfo.traversesSymlinks)) {
        return;
    }

    String relativePath = rootPathInfo.path.replace(
        remoteFileSep.charAt(0), File.separatorChar);

    if (file.isDirectory()) {
        processIncludeDirectory(file, relativePath);
    } else if (matchesOriginalPattern(originalPattern, relativePath)) {
        accountForIncludedFile(relativePath);
    }
}

private IncludeRootPath resolveIncludeRootPath(AntFTPFile file) {
    forceRemoteSensitivityCheck();

    if (canUseFastRelativePath()) {
        return new IncludeRootPath(file.getFastRelativePath(), false);
    }

    try {
        return new IncludeRootPath(file.getRelativePath(),
                                   file.isTraverseSymlinks());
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

private void processIncludeDirectory(AntFTPFile directory,
                                     String relativePath) {
    if (relativePath.length() > 0 && isIncluded(relativePath)) {
        accountForIncludedDir(relativePath, directory, true);
        return;
    }

    scandir(directory.getAbsolutePath(),
            appendFileSeparator(relativePath), true);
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

private static class IncludeRootPath {
    private final String path;
    private final boolean traversesSymlinks;

    private IncludeRootPath(String path, boolean traversesSymlinks) {
        this.path = path;
        this.traversesSymlinks = traversesSymlinks;
    }
}