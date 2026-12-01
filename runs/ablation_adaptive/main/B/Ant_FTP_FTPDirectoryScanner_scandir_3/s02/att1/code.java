protected void scandir(String dir, String vpath, boolean fast) {
    if (fast && hasBeenScanned(vpath)) {
        return;
    }
    if (!changeWorkingDirectory(dir)) {
        return;
    }
    String completePath = getCompletePath(vpath);
    FTPFile[] newfiles = listFiles(completePath, false);

    if (newfiles == null) {
        changeToParentDirectory();
        return;
    }
    processFiles(newfiles, vpath, completePath, fast);
    changeToParentDirectory();
}

private boolean changeWorkingDirectory(String dir) {
    try {
        return ftp.changeWorkingDirectory(dir);
    } catch (IOException e) {
        throw new BuildException("Error while communicating with FTP server: ", e);
    }
}

private String getCompletePath(String vpath) {
    if (!vpath.equals("")) {
        return rootPath + remoteFileSep + vpath.replace(File.separatorChar, remoteFileSep.charAt(0));
    } else {
        return rootPath;
    }
}

private void processFiles(FTPFile[] files, String vpath, String completePath, boolean fast) {
    for (FTPFile file : files) {
        if (file != null && !file.getName().equals(".") && !file.getName().equals("..")) {
            String name = vpath + file.getName();
            scannedDirs.put(name, new FTPFileProxy(file));
            processFile(file, name, completePath, fast);
        }
    }
}

private void processFile(FTPFile file, String name, String completePath, boolean fast) {
    if (isFunctioningAsDirectory(ftp, dir, file)) {
        processDirectory(file, name, completePath, fast);
    } else {
        processNonDirectory(file, name);
    }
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

private void processNonDirectory(FTPFile file, String name) {
    if (!isFollowSymlinks() && file.isSymbolicLink()) {
        filesExcluded.addElement(name);
    } else if (isFunctioningAsFile(ftp, dir, file)) {
        accountForIncludedFile(name);
    }
}

private void changeToParentDirectory() {
    try {
        ftp.changeToParentDirectory();
    } catch (IOException e) {
        throw new BuildException("Error while communicating with FTP server: ", e);
    }
}