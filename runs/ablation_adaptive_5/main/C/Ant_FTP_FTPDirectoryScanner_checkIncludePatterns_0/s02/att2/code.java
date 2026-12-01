private void checkIncludePatterns() {
    Hashtable roots = getIncludeRoots();
    AntFTPFile baseFile = getBaseFTPFile();

    rootPath = baseFile.getAbsolutePath();

    if (roots.containsKey("")) {
        scandir(rootPath, "", true);
        return;
    }

    scanIncludeRoots(roots, baseFile);
}

private Hashtable getIncludeRoots() {
    Hashtable roots = new Hashtable();

    for (int i = 0; i < includes.length; i++) {
        String root = SelectorUtils.rtrimWildcardTokens(includes[i]);
        roots.put(root, includes[i]);
    }

    return roots;
}

private AntFTPFile getBaseFTPFile() {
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

private void scanIncludeRoots(Hashtable roots, AntFTPFile baseFile) {
    Enumeration rootNames = roots.keys();

    while (rootNames.hasMoreElements()) {
        String root = (String) rootNames.nextElement();
        String pattern = (String) roots.get(root);
        scanIncludeRoot(baseFile, root, pattern);
    }
}

private void scanIncludeRoot(AntFTPFile baseFile, String root,
                             String originalPattern) {
    AntFTPFile file = new AntFTPFile(baseFile, root);

    if (!file.exists()) {
        return;
    }

    forceRemoteSensitivityCheck();

    if (canUseFastRelativePath()) {
        processIncludeRoot(file, originalPattern,
                           file.getFastRelativePath(), false);
        return;
    }

    processVerifiedIncludeRoot(file, originalPattern);
}

private boolean canUseFastRelativePath() {
    return remoteSensitivityChecked
        && remoteSystemCaseSensitive
        && isFollowSymlinks();
}

private void processVerifiedIncludeRoot(AntFTPFile file,
                                        String originalPattern) {
    try {
        processIncludeRoot(
            file,
            originalPattern,
            file.getRelativePath(),
            file.isTraverseSymlinks());
    } catch (IOException e) {
        throw new BuildException(e, getLocation());
    } catch (BuildException e) {
        return;
    }
}

private void processIncludeRoot(AntFTPFile file, String originalPattern,
                                String path, boolean traversesSymlinks) {
    if (!isFollowSymlinks() && traversesSymlinks) {
        return;
    }

    String relativePath = path.replace(
        remoteFileSep.charAt(0), File.separatorChar);

    if (file.isDirectory()) {
        processIncludeDirectory(file, relativePath);
    } else {
        processIncludeFile(originalPattern, relativePath);
    }
}

private void processIncludeDirectory(AntFTPFile directory,
                                     String relativePath) {
    if (relativePath.length() > 0 && isIncluded(relativePath)) {
        accountForIncludedDir(relativePath, directory, true);
        return;
    }

    scandir(
        directory.getAbsolutePath(),
        addTrailingSeparator(relativePath),
        true);
}

private String addTrailingSeparator(String path) {
    if (path.length() == 0
        || path.charAt(path.length() - 1) == File.separatorChar) {
        return path;
    }

    return path + File.separatorChar;
}

private void processIncludeFile(String originalPattern,
                                String relativePath) {
    if (patternsMatch(originalPattern, relativePath)) {
        accountForIncludedFile(relativePath);
    }
}

private boolean patternsMatch(String originalPattern,
                              String relativePath) {
    if (isCaseSensitive) {
        return originalPattern.equals(relativePath);
    }

    return originalPattern.equalsIgnoreCase(relativePath);
}