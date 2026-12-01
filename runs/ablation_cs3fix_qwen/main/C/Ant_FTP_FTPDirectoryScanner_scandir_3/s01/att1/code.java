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
        
        processFilesAndDirectories(newfiles, vpath, completePath, fast);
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

private void processFilesAndDirectories(FTPFile[] files, String vpath, 
                                       String completePath, boolean fast) {
    for (int i = 0; i < files.length; i++) {
        FTPFile file = files[i];
        if (isValidFileEntry(file)) {
            String name = vpath + file.getName();
            scannedDirs.put(name, new FTPFileProxy(file));
            
            if (isFunctioningAsDirectory(ftp, vpath, file)) {
                processDirectoryEntry(file, name, completePath, fast);
            } else {
                processFileEntry(file, name, vpath, fast);
            }
        }
    }
}

private boolean isValidFileEntry(FTPFile file) {
    return file != null 
        && !file.getName().equals(".") 
        && !file.getName().equals("..");
}

private void processDirectoryEntry(FTPFile file, String name, 
                                  String completePath, boolean fast) {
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

private void processFileEntry(FTPFile file, String name, 
                             String vpath, boolean fast) {
    if (!isFollowSymlinks() && file.isSymbolicLink()) {
        filesExcluded.addElement(name);
    } else if (isFunctioningAsFile(ftp, vpath, file)) {
        accountForIncludedFile(name);
    }
}