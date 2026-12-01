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
    String completePath = getCompletePath(vpath);
    FTPFile[] files = listFiles(completePath, false);

    if (files == null) {
        return;
    }

    for (int i = 0; i < files.length; i++) {
        FTPFile file = files[i];
        if (isScannable(file)) {
            processFile(dir, vpath, completePath, file, fast);
        }
    }
}

private String getCompletePath(String vpath) {
    if (vpath.length() == 0) {
        return rootPath;
    }

    return rootPath + remoteFileSep
        + vpath.replace(File.separatorChar, remoteFileSep.charAt(0));
}

private boolean isScannable(FTPFile file) {
    return file != null
        && !".".equals(file.getName())
        && !"..".equals(file.getName());
}

private void processFile(String dir, String vpath, String completePath,
                         FTPFile file, boolean fast) throws IOException {
    String name = vpath + file.getName();
    scannedDirs.put(name, new FTPFileProxy(file));

    if (isFunctioningAsDirectory(ftp, dir, file)) {
        processDirectory(file, name, completePath, fast);
    } else {
        processRegularFile(dir, file, name);
    }
}

private void processDirectory(FTPFile file, String name,
                              String completePath, boolean fast) {
    if (isExcludedSymbolicLink(file)) {
        dirsExcluded.addElement(name);
        return;
    }

    if (isIncluded(name)) {
        accountForIncludedDir(
            name, new AntFTPFile(ftp, file, completePath), fast);
    } else {
        dirsNotIncluded.addElement(name);
        if (fast && couldHoldIncluded(name)) {
            scanChildDirectory(file, name, fast);
        }
    }

    if (!fast) {
        scanChildDirectory(file, name, false);
    }
}

private void processRegularFile(String dir, FTPFile file, String name)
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

private void scanChildDirectory(FTPFile file, String name, boolean fast) {
    scandir(file.getName(), name + File.separator, fast);
}