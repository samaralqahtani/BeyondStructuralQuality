private void checkIncludePatterns() {
    Hashtable newroots = createIncludePatternRoots();
    
    if (remotedir == null) {
        initializeRemoteDirectory();
    }
    
    AntFTPFile baseFTPFile = new AntFTPRootFile(ftp, remotedir);
    rootPath = baseFTPFile.getAbsolutePath();
    
    if (shouldScanAllDirectories(newroots)) {
        scandir(rootPath, "", true);
    } else {
        processIncludePatterns(newroots, baseFTPFile);
    }
}

private Hashtable createIncludePatternRoots() {
    Hashtable newroots = new Hashtable();
    for (int icounter = 0; icounter < includes.length; icounter++) {
        String newpattern = SelectorUtils.rtrimWildcardTokens(includes[icounter]);
        newroots.put(newpattern, includes[icounter]);
    }
    return newroots;
}

private void initializeRemoteDirectory() {
    try {
        remotedir = ftp.printWorkingDirectory();
    } catch (IOException e) {
        throw new BuildException("could not read current ftp directory", getLocation());
    }
}

private boolean shouldScanAllDirectories(Hashtable newroots) {
    return newroots.containsKey("");
}

private void processIncludePatterns(Hashtable newroots, AntFTPFile baseFTPFile) {
    Enumeration enum2 = newroots.keys();
    while (enum2.hasMoreElements()) {
        String currentelement = (String) enum2.nextElement();
        String originalpattern = (String) newroots.get(currentelement);
        
        ProcessPatternResult result = processPattern(currentelement, baseFTPFile);
        
        if (result.isOK && shouldFollowSymlinks(result.traversesSymlinks)) {
            handlePatternMatch(result.path, currentelement, originalpattern, 
                             result.myfile, result.isDirectory);
        }
    }
}

private ProcessPatternResult processPattern(String currentelement, AntFTPFile baseFTPFile) {
    ProcessPatternResult result = new ProcessPatternResult();
    result.myfile = new AntFTPFile(baseFTPFile, currentelement);
    
    if (result.myfile.exists()) {
        result = extractFilePathInfo(result);
    } else {
        result.isOK = false;
    }
    
    return result;
}

private ProcessPatternResult extractFilePathInfo(ProcessPatternResult result) {
    forceRemoteSensitivityCheck();
    
    if (remoteSensitivityChecked && remoteSystemCaseSensitive && isFollowSymlinks()) {
        result.path = result.myfile.getFastRelativePath();
    } else {
        try {
            result.path = result.myfile.getRelativePath();
            result.traversesSymlinks = result.myfile.isTraverseSymlinks();
        } catch (IOException be) {
            throw new BuildException(be, getLocation());
        } catch (BuildException be) {
            result.isOK = false;
        }
    }
    
    return result;
}

private boolean shouldFollowSymlinks(boolean traversesSymlinks) {
    return isFollowSymlinks() || !traversesSymlinks;
}

private void handlePatternMatch(String path, String currentelement, 
                               String originalpattern, AntFTPFile myfile, 
                               boolean isDirectory) {
    currentelement = path.replace(remoteFileSep.charAt(0), File.separatorChar);
    
    if (isDirectory) {
        handleDirectoryMatch(currentelement, myfile);
    } else {
        handleFileMatch(currentelement, originalpattern);
    }
}

private void handleDirectoryMatch(String currentelement, AntFTPFile myfile) {
    if (isIncluded(currentelement) && currentelement.length() > 0) {
        accountForIncludedDir(currentelement, myfile, true);
    } else {
        String adjustedElement = adjustDirectoryPath(currentelement);
        scandir(myfile.getAbsolutePath(), adjustedElement, true);
    }
}

private String adjustDirectoryPath(String currentelement) {
    if (currentelement.length() > 0 && 
        currentelement.charAt(currentelement.length() - 1) != File.separatorChar) {
        currentelement = currentelement + File.separatorChar;
    }
    return currentelement;
}

private void handleFileMatch(String currentelement, String originalpattern) {
    if ((isCaseSensitive && originalpattern.equals(currentelement)) ||
        (!isCaseSensitive && originalpattern.equalsIgnoreCase(currentelement))) {
        accountForIncludedFile(currentelement);
    }
}

private class ProcessPatternResult {
    AntFTPFile myfile;
    String path;
    boolean isOK = true;
    boolean traversesSymlinks = false;
    
    boolean isDirectory() {
        return myfile != null && myfile.isDirectory();
    }
}