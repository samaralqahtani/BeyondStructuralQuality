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
        processSinglePattern(currentelement, originalpattern, baseFTPFile);
    }
}

private void processSinglePattern(String currentelement, String originalpattern, AntFTPFile baseFTPFile) {
    AntFTPFile myfile = new AntFTPFile(baseFTPFile, currentelement);
    boolean isOK = true;
    boolean traversesSymlinks = false;
    String path = null;

    if (!myfile.exists()) {
        isOK = false;
    } else {
        path = getFilePath(myfile);
        if (path == null) {
            isOK = false;
        } else {
            traversesSymlinks = myfile.isTraverseSymlinks();
        }
    }

    if (isOK) {
        processValidFile(path, currentelement, originalpattern, myfile, traversesSymlinks);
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

private void processValidFile(String path, String currentelement, String originalpattern, 
                             AntFTPFile myfile, boolean traversesSymlinks) {
    currentelement = path.replace(remoteFileSep.charAt(0), File.separatorChar);
    
    if (shouldSkipSymlink(traversesSymlinks)) {
        return;
    }

    if (myfile.isDirectory()) {
        processDirectory(currentelement, myfile);
    } else {
        processFile(currentelement, originalpattern);
    }
}

private boolean shouldSkipSymlink(boolean traversesSymlinks) {
    return !isFollowSymlinks() && traversesSymlinks;
}

private void processDirectory(String currentelement, AntFTPFile myfile) {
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
    boolean matches = (isCaseSensitive && originalpattern.equals(currentelement)) ||
                     (!isCaseSensitive && originalpattern.equalsIgnoreCase(currentelement));
    
    if (matches) {
        accountForIncludedFile(currentelement);
    }
}