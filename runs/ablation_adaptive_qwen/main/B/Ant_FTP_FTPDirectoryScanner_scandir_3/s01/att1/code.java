protected void scandir(String dir, String vpath, boolean fast) {
    // avoid double scanning of directories, can only happen in fast mode
    if (fast && hasBeenScanned(vpath)) {
        return;
    }
    
    try {
        if (!ftp.changeWorkingDirectory(dir)) {
            return;
        }
        
        String completePath = buildCompletePath(vpath);
        FTPFile[] newfiles = listFiles(completePath, false);

        if (newfiles == null) {
            ftp.changeToParentDirectory();
            return;
        }
        
        processFiles(newfiles, vpath, completePath, fast);
        ftp.changeToParentDirectory();
        
    } catch (IOException e) {
        throw new BuildException("Error while communicating with FTP server: ", e);
    }
}

private String buildCompletePath(String vpath) {
    if (!vpath.equals("")) {
        return rootPath + remoteFileSep 
            + vpath.replace(File.separatorChar, remoteFileSep.charAt(0));
    } else {
        return rootPath;
    }
}

private void processFiles(FTPFile[] files, String vpath, String completePath, boolean fast) {
    for (int i = 0; i < files.length; i++) {
        FTPFile file = files[i];
        if (isValidFile(file)) {
            String name = vpath + file.getName();
            scannedDirs.put(name, new FTPFileProxy(file));
            
            if (isFunctioningAsDirectory(ftp, vpath, file)) {
                processDirectory(file, name, completePath, fast);
            } else {
                processFile(file, name, vpath, fast);
            }
        }
    }
}

private boolean isValidFile(FTPFile file) {
    return file != null 
        && !file.getName().equals(".") 
        && !file.getName().equals("..");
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

private void processFile(FTPFile file, String name, String dir, boolean fast) {
    if (!isFollowSymlinks() && file.isSymbolicLink()) {
        filesExcluded.addElement(name);
    } else if (isFunctioningAsFile(ftp, dir, file)) {
        accountForIncludedFile(name);
    }
}