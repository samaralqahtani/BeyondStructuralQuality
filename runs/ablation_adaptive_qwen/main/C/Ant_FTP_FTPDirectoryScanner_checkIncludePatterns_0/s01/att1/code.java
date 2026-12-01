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
        
        ProcessPatternResult result = processPattern(currentelement, originalpattern, baseFTPFile);
        if (!result.isOK) {
            continue;
        }
        
        if (shouldSkipSymlink(result, currentelement)) {
            continue;
        }
        
        handleFileOrDirectory(result, currentelement, originalpattern);
    }
}

private ProcessPatternResult processPattern(String currentelement, String originalpattern, 
                                          AntFTPFile baseFTPFile) {
    AntFTPFile myfile = new AntFTPFile(baseFTPFile, currentelement);
    ProcessPatternResult result = new ProcessPatternResult();
    result.myfile = myfile;
    
    if (!myfile.exists()) {
        result.isOK = false;
        return result;
    }
    
    forceRemoteSensitivityCheck();
    
    if (remoteSensitivityChecked && remoteSystemCaseSensitive && isFollowSymlinks()) {
        result.path = myfile.getFastRelativePath();
        result.isOK = true;
    } else {
        handleCaseInsensitiveFileSystem(result, myfile);
    }
    
    return result;
}

private void handleCaseInsensitiveFileSystem(ProcessPatternResult result, AntFTPFile myfile) {
    try {
        result.path = myfile.getRelativePath();
        result.traversesSymlinks = myfile.isTraverseSymlinks();
        result.isOK = true;
    } catch (IOException be) {
        throw new BuildException(be, getLocation());
    } catch (BuildException be) {
        result.isOK = false;
    }
}

private boolean shouldSkipSymlink(ProcessPatternResult result, String currentelement) {
    currentelement = result.path.replace(remoteFileSep.charAt(0), File.separatorChar);
    return !isFollowSymlinks() && result.traversesSymlinks;
}

private void handleFileOrDirectory(ProcessPatternResult result, String currentelement, 
                                 String originalpattern) {
    currentelement = result.path.replace(remoteFileSep.charAt(0), File.separatorChar);
    
    if (result.myfile.isDirectory()) {
        handleDirectory(result, currentelement);
    } else {
        handleFile(result, currentelement, originalpattern);
    }
}

private void handleDirectory(ProcessPatternResult result, String currentelement) {
    if (isIncluded(currentelement) && currentelement.length() > 0) {
        accountForIncludedDir(currentelement, result.myfile, true);
    } else {
        if (currentelement.length() > 0) {
            if (currentelement.charAt(currentelement.length() - 1) != File.separatorChar) {
                currentelement = currentelement + File.separatorChar;
            }
        }
        scandir(result.myfile.getAbsolutePath(), currentelement, true);
    }
}

private void handleFile(ProcessPatternResult result, String currentelement, 
                      String originalpattern) {
    if (isCaseSensitive && originalpattern.equals(currentelement)) {
        accountForIncludedFile(currentelement);
    } else if (!isCaseSensitive && originalpattern.equalsIgnoreCase(currentelement)) {
        accountForIncludedFile(currentelement);
    }
}

private static class ProcessPatternResult {
    AntFTPFile myfile;
    String path;
    boolean traversesSymlinks = false;
    boolean isOK = true;
}