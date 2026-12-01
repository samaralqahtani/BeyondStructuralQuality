private void checkIncludePatterns() {
    Hashtable newroots = createNewRoots();
    
    if (remotedir == null) {
        initializeRemoteDir();
    }
    
    AntFTPFile baseFTPFile = new AntFTPRootFile(ftp, remotedir);
    rootPath = baseFTPFile.getAbsolutePath();
    
    if (shouldScanAll(newroots)) {
        scandir(rootPath, "", true);
    } else {
        processIncludePatterns(newroots, baseFTPFile);
    }
}

private Hashtable createNewRoots() {
    Hashtable newroots = new Hashtable();
    for (int icounter = 0; icounter < includes.length; icounter++) {
        String newpattern = SelectorUtils.rtrimWildcardTokens(includes[icounter]);
        newroots.put(newpattern, includes[icounter]);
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

private boolean shouldScanAll(Hashtable newroots) {
    return newroots.containsKey("");
}

private void processIncludePatterns(Hashtable newroots, AntFTPFile baseFTPFile) {
    Enumeration enum2 = newroots.keys();
    while (enum2.hasMoreElements()) {
        String currentelement = (String) enum2.nextElement();
        String originalpattern = (String) newroots.get(currentelement);
        
        AntFTPFile myfile = new AntFTPFile(baseFTPFile, currentelement);
        if (!myfile.exists()) {
            continue;
        }
        
        String path = getFilePath(myfile);
        if (path == null) {
            continue;
        }
        
        currentelement = path.replace(remoteFileSep.charAt(0), File.separatorChar);
        
        if (shouldSkipSymlinkTraversal(myfile, currentelement)) {
            continue;
        }
        
        processFileOrDirectory(myfile, currentelement, originalpattern);
    }
}

private String getFilePath(AntFTPFile myfile) {
    forceRemoteSensitivityCheck();
    
    if (remoteSensitivityChecked && remoteSystemCaseSensitive && isFollowSymlinks()) {
        return myfile.getFastRelativePath();
    } else {
        try {
            return myfile.getRelativePath();
        } catch (IOException be) {
            throw new BuildException(be, getLocation());
        } catch (BuildException be) {
            return null;
        }
    }
}

private boolean shouldSkipSymlinkTraversal(AntFTPFile myfile, String currentelement) {
    return !isFollowSymlinks() && myfile.isTraverseSymlinks();
}

private void processFileOrDirectory(AntFTPFile myfile, String currentelement, String originalpattern) {
    if (myfile.isDirectory()) {
        processDirectory(myfile, currentelement);
    } else {
        processFile(currentelement, originalpattern);
    }
}

private void processDirectory(AntFTPFile myfile, String currentelement) {
    if (isIncluded(currentelement) && currentelement.length() > 0) {
        accountForIncludedDir(currentelement, myfile, true);
    } else {
        if (currentelement.length() > 0) {
            if (currentelement.charAt(currentelement.length() - 1) != File.separatorChar) {
                currentelement = currentelement + File.separatorChar;
            }
        }
        scandir(myfile.getAbsolutePath(), currentelement, true);
    }
}

private void processFile(String currentelement, String originalpattern) {
    boolean matchesCaseSensitive = isCaseSensitive && originalpattern.equals(currentelement);
    boolean matchesIgnoreCase = !isCaseSensitive && originalpattern.equalsIgnoreCase(currentelement);
    
    if (matchesCaseSensitive || matchesIgnoreCase) {
        accountForIncludedFile(currentelement);
    }
}