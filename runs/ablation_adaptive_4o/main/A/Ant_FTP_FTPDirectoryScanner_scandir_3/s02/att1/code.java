protected void scandir(String dir, String vpath, boolean fast) {
    if (fast && hasBeenScanned(vpath)) {
        return;
    }

    try {
        if (!ftp.changeWorkingDirectory(dir)) {
            return;
        }

        String completePath = buildCompletePath(vpath);
        FTPFile[] newFiles = listFiles(completePath, false);

        if (newFiles == null) {
            ftp.changeToParentDirectory();
            return;
        }

        processFiles(newFiles, dir, vpath, completePath, fast);
        ftp.changeToParentDirectory();
    } catch (IOException e) {
        throw new BuildException("Error while communicating with FTP server: ", e);
    }
}

private String buildCompletePath(String vpath) {
    if (!vpath.isEmpty()) {
        return rootPath + remoteFileSep + vpath.replace(File.separatorChar, remoteFileSep.charAt(0));
    }
    return rootPath;
}

private void processFiles(FTPFile[] files, String dir, String vpath, String completePath, boolean fast) {
    for (FTPFile file : files) {
        if (file == null || isSpecialDirectory(file)) {
            continue;
        }

        String name = vpath + file.getName();
        scannedDirs.put(name, new FTPFileProxy(file));

        if (isFunctioningAsDirectory(ftp, dir, file)) {
            processDirectory(file, name, completePath, fast);
        } else {
            processFile(file, name);
        }
    }
}

private boolean isSpecialDirectory(FTPFile file) {
    return file.getName().equals(".") || file.getName().equals("..");
}

private void processDirectory(FTPFile file, String name, String completePath, boolean fast) {
    boolean slowScanAllowed = true;

    if (!isFollowSymlinks() && file.isSymbolicLink()) {
        dirsExcluded.addElement(name);
        slowScanAllowed = false;
    } else if (isIncluded(name)) {
        accountForIncludedDir(name, new AntFTPFile(ftp, file, completePath), fast);
    } else {
        dirsNotIncluded.addElement(name);
        if (fast && couldHoldIncluded(name)) {
            scandir(file.getName(), name + File.separator, fast);
        }
    }

    if (!fast && slowScanAllowed) {
        scandir(file.getName(), name + File.separator, fast);
    }
}

private void processFile(FTPFile file, String name) {
    if (!isFollowSymlinks() && file.isSymbolicLink()) {
        filesExcluded.addElement(name);
    } else if (isFunctioningAsFile(ftp, dir, file)) {
        accountForIncludedFile(name);
    }
}