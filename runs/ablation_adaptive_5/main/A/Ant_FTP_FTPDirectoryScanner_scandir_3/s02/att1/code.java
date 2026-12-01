protected void scandir(String dir, String vpath, boolean fast) {
    if (fast && hasBeenScanned(vpath)) {
        return;
    }

    try {
        if (!ftp.changeWorkingDirectory(dir)) {
            return;
        }

        try {
            scanCurrentDirectory(dir, vpath, fast);
        } finally {
            ftp.changeToParentDirectory();
        }
    } catch (IOException e) {
        throw new BuildException(
            "Error while communicating with FTP server: ", e);
    }
}

private void scanCurrentDirectory(String dir, String vpath, boolean fast)
        throws IOException {
    String completePath = createCompletePath(vpath);
    FTPFile[] files = listFiles(completePath, false);

    if (files == null) {
        return;
    }

    for (FTPFile file : files) {
        if (isScannable(file)) {
            scanEntry(dir, vpath, completePath, file, fast);
        }
    }
}

private String createCompletePath(String vpath) {
    if (vpath.length() == 0) {
        return rootPath;
    }

    return rootPath + remoteFileSep
        + vpath.replace(File.separatorChar, remoteFileSep.charAt(0));
}

private boolean isScannable(FTPFile file) {
    if (file == null) {
        return false;
    }

    String name = file.getName();
    return !".".equals(name) && !"..".equals(name);
}

private void scanEntry(String dir, String vpath, String completePath,
                       FTPFile file, boolean fast) throws IOException {
    String name = vpath + file.getName();
    scannedDirs.put(name, new FTPFileProxy(file));

    if (isFunctioningAsDirectory(ftp, dir, file)) {
        scanDirectory(file, name, completePath, fast);
    } else {
        scanFile(dir, file, name);
    }
}

private void scanDirectory(FTPFile file, String name, String completePath,
                           boolean fast) throws IOException {
    if (isExcludedSymbolicLink(file)) {
        dirsExcluded.addElement(name);
        return;
    }

    accountForDirectory(file, name, completePath, fast);

    if (!fast) {
        scandir(file.getName(), name + File.separator, false);
    }
}

private void accountForDirectory(FTPFile file, String name,
                                 String completePath, boolean fast)
        throws IOException {
    if (isIncluded(name)) {
        accountForIncludedDir(
            name, new AntFTPFile(ftp, file, completePath), fast);
        return;
    }

    dirsNotIncluded.addElement(name);
    if (fast && couldHoldIncluded(name)) {
        scandir(file.getName(), name + File.separator, true);
    }
}

private void scanFile(String dir, FTPFile file, String name)
        throws IOException {
    if (isExcludedSymbolicLink(file)) {
        filesExcluded.addElement(name);
    } else if (isFunctioningAsFile(ftp, dir, file)) {
        accountForIncludedFile(name);
    }
}

private boolean isExcludedSymbolicLink(FTPFile file) {
    return !isFollowSymlinks() && file.isSymbolicLink();
}