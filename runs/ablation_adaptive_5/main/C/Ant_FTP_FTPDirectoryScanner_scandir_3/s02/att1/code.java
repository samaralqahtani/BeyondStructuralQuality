protected void scandir(String dir, String vpath, boolean fast) {
    if (fast && hasBeenScanned(vpath)) {
        return;
    }

    boolean directoryChanged = false;
    try {
        directoryChanged = ftp.changeWorkingDirectory(dir);
        if (!directoryChanged) {
            return;
        }

        String completePath = getCompletePath(vpath);
        FTPFile[] files = listFiles(completePath, false);
        if (files == null) {
            return;
        }

        for (int i = 0; i < files.length; i++) {
            processFile(files[i], dir, vpath, completePath, fast);
        }
    } catch (IOException e) {
        throw new BuildException("Error while communicating with FTP server: ", e);
    } finally {
        if (directoryChanged) {
            try {
                ftp.changeToParentDirectory();
            } catch (IOException e) {
                throw new BuildException(
                    "Error while communicating with FTP server: ", e);
            }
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

private void processFile(FTPFile file, String dir, String vpath,
                         String completePath, boolean fast)
    throws IOException {
    if (file == null || isParentDirectoryEntry(file.getName())) {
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

private boolean isParentDirectoryEntry(String name) {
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
        if (fast && couldHoldIncluded(name)) {
            scanChildDirectory(file, name, fast);
        }
    }

    if (!fast) {
        scanChildDirectory(file, name, fast);
    }
}

private void scanChildDirectory(FTPFile file, String name, boolean fast) {
    scandir(file.getName(), name + File.separator, fast);
}

private void processRegularFile(FTPFile file, String dir, String name)
    throws IOException {
    if (!isFollowSymlinks() && file.isSymbolicLink()) {
        filesExcluded.addElement(name);
    } else if (isFunctioningAsFile(ftp, dir, file)) {
        accountForIncludedFile(name);
    }
}