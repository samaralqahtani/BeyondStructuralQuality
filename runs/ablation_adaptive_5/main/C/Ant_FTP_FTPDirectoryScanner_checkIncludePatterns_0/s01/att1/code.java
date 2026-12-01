private void checkIncludePatterns() {
    Hashtable roots = collectIncludeRoots();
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

private Hashtable collectIncludeRoots() {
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

private void processIncludeRoot(AntFTPFile baseFTPFile,
                                String rootName,
                                String originalPattern) {
    AntFTPFile file = new AntFTPFile(baseFTPFile, rootName);

    if (!file.exists()) {
        return;
    }

    String relativePath = resolveRelativePath(file);
    if (relativePath == null) {
        return;
    }

    relativePath = relativePath.replace(
        remoteFileSep.charAt(0), File.separatorChar);

    if (file.isDirectory()) {
        processIncludeDirectory(file, relativePath);
    } else {
        processIncludeFile(relativePath, originalPattern);
    }
}

private String resolveRelativePath(AntFTPFile file) {
    forceRemoteSensitivityCheck();

    if (remoteSensitivityChecked
        && remoteSystemCaseSensitive
        && isFollowSymlinks()) {
        return file.getFastRelativePath();
    }

    try {
        String path = file.getRelativePath();
        boolean traversesSymlinks = file.isTraverseSymlinks();

        if (!isFollowSymlinks() && traversesSymlinks) {
            return null;
        }

        return path;
    } catch (IOException e) {
        throw new BuildException(e, getLocation());
    } catch (BuildException e) {
        return null;
    }
}

private void processIncludeDirectory(AntFTPFile directory,
                                     String relativePath) {
    if (relativePath.length() > 0 && isIncluded(relativePath)) {
        accountForIncludedDir(relativePath, directory, true);
        return;
    }

    String scanPath = appendFileSeparator(relativePath);
    scandir(directory.getAbsolutePath(), scanPath, true);
}

private String appendFileSeparator(String path) {
    if (path.length() == 0
        || path.charAt(path.length() - 1) == File.separatorChar) {
        return path;
    }

    return path + File.separatorChar;
}

private void processIncludeFile(String relativePath,
                                String originalPattern) {
    boolean matches;

    if (isCaseSensitive) {
        matches = originalPattern.equals(relativePath);
    } else {
        matches = originalPattern.equalsIgnoreCase(relativePath);
    }

    if (matches) {
        accountForIncludedFile(relativePath);
    }
}