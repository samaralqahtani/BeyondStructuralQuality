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
        processFile(files[i], dir, vpath, completePath, fast);
    }
}

private String getCompletePath(String vpath) {
    if ("".equals(vpath)) {
        return rootPath;
    }

    return rootPath + remoteFileSep
        + vpath.replace(File.separatorChar, remoteFileSep.charAt(0));
}

private void processFile(FTPFile file, String dir, String vpath,
                         String completePath, boolean fast)
    throws IOException {
    if (isIgnoredFile(file)) {
        return;
    }

    String name = vpath + file.getName();
    scannedDirs.put(name, new FTPFileProxy(file));

    if (isFunctioningAsDirectory(ftp, dir, file)) {
        processDirectory(file, name, completePath, fast);
    } else {
        processRegularFile(file, dir, name);
    }
}

private boolean isIgnoredFile(FTPFile file) {
    if (file == null) {
        return true;
    }

    String name = file.getName();
    return ".".equals(name) || "..".equals(name);
}

private void processDirectory(FTPFile file, String name,
                              String completePath, boolean fast)
    throws IOException {
    if (!isFollowSymlinks() && file.isSymbolicLink()) {
        dirsExcluded.addElement(name);
        return;
    }

    if (isIncluded(name)) {
        accountForIncludedDir(
            name, new AntFTPFile(ftp, file, completePath), fast);
    } else {
        dirsNotIncluded.addElement(name);
        scanFastDirectoryIfNeeded(file, name, fast);
    }

    if (!fast) {
        scanChildDirectory(file, name, false);
    }
}

private void scanFastDirectoryIfNeeded(FTPFile file, String name,
                                       boolean fast) {
    if (fast && couldHoldIncluded(name)) {
        scanChildDirectory(file, name, true);
    }
}

private void scanChildDirectory(FTPFile file, String name, boolean fast) {
    scandir(file.getName(), name + File.separator, fast);
}

private void processRegularFile(FTPFile file, String dir, String name) {
    if (!isFollowSymlinks() && file.isSymbolicLink()) {
        filesExcluded.addElement(name);
    } else if (isFunctioningAsFile(ftp, dir, file)) {
        accountForIncludedFile(name);
    }
}