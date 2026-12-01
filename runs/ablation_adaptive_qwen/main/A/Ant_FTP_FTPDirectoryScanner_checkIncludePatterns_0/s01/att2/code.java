private void checkIncludePatterns() {
    Hashtable<String, String> newroots = createNewRoots();
    
    if (remotedir == null) {
        initializeRemoteDir();
    }
    
    AntFTPFile baseFTPFile = new AntFTPRootFile(ftp, remotedir);
    rootPath = baseFTPFile.getAbsolutePath();
    
    if (shouldScanEverything(newroots)) {
        scandir(rootPath, "", true);
    } else {
        processIncludePatterns(newroots, baseFTPFile);
    }
}

private Hashtable<String, String> createNewRoots() {
    Hashtable<String, String> newroots = new Hashtable<>();
    for (String include : includes) {
        String newpattern = SelectorUtils.rtrimWildcardTokens(include);
        newroots.put(newpattern, include);
    }
    return newroots;
}

private void initializeRemoteDir() {
    try {
        remotedir = ftp.printWorkingDirectory();
    } catch (IOException e) {
        throw new BuildException("could not read current ftp directory", getLocation());
    }
}

private boolean shouldScanEverything(Hashtable<String, String> newroots) {
    return newroots.containsKey("");
}

private void processIncludePatterns(Hashtable<String, String> newroots, AntFTPFile baseFTPFile) {
    Enumeration<String> enum2 = newroots.keys();
    while (enum2.hasMoreElements()) {
        String currentelement = enum2.nextElement();
        String originalpattern = newroots.get(currentelement);
        processPattern(currentelement, originalpattern, baseFTPFile);
    }
}

private void processPattern(String currentelement, String originalpattern, AntFTPFile baseFTPFile) {
    AntFTPFile myfile = new AntFTPFile(baseFTPFile, currentelement);
    
    if (!myfile.exists()) {
        return;
    }
    
    try {
        String path = getFilePath(myfile);
        boolean traversesSymlinks = myfile.isTraverseSymlinks();
        
        if (shouldSkipSymlink(traversesSymlinks)) {
            return;
        }
        
        currentelement = path.replace(remoteFileSep.charAt(0), File.separatorChar);
        
        if (myfile.isDirectory()) {
            processDirectory(currentelement, myfile);
        } else {
            processFile(currentelement, originalpattern);
        }
    } catch (IOException | BuildException e) {
        throw new BuildException(e, getLocation());
    }
}

private String getFilePath(AntFTPFile myfile) throws IOException {
    forceRemoteSensitivityCheck();
    if (remoteSensitivityChecked && remoteSystemCaseSensitive && isFollowSymlinks()) {
        return myfile.getFastRelativePath();
    } else {
        return myfile.getRelativePath();
    }
}

private boolean shouldSkipSymlink(boolean traversesSymlinks) {
    return !isFollowSymlinks() && traversesSymlinks;
}

private void processDirectory(String currentelement, AntFTPFile myfile) {
    if (isIncluded(currentelement) && currentelement.length() > 0) {
        accountForIncludedDir(currentelement, myfile, true);
    } else {
        String elementPath = ensureEndsWithSeparator(currentelement);
        scandir(myfile.getAbsolutePath(), elementPath, true);
    }
}

private String ensureEndsWithSeparator(String path) {
    if (path.length() > 0 && path.charAt(path.length() - 1) != File.separatorChar) {
        return path + File.separatorChar;
    }
    return path;
}

private void processFile(String currentelement, String originalpattern) {
    if ((isCaseSensitive && originalpattern.equals(currentelement)) ||
        (!isCaseSensitive && originalpattern.equalsIgnoreCase(currentelement))) {
        accountForIncludedFile(currentelement);
    }
}