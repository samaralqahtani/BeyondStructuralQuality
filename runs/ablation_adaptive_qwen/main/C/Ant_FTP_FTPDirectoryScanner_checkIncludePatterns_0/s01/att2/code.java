private void checkIncludePatterns() {
    Hashtable newroots = createIncludePatternMap();
    
    if (remotedir == null) {
        initializeRemoteDirectory();
    }
    
    AntFTPFile baseFTPFile = new AntFTPRootFile(ftp, remotedir);
    rootPath = baseFTPFile.getAbsolutePath();
    
    if (shouldScanEverything(newroots)) {
        scandir(rootPath, "", true);
    } else {
        processIncludePatterns(newroots, baseFTPFile);
    }
}

private Hashtable createIncludePatternMap() {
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

private boolean shouldScanEverything(Hashtable newroots) {
    return newroots.containsKey("");
}

private void processIncludePatterns(Hashtable newroots, AntFTPFile baseFTPFile) {
    Enumeration enum2 = newroots.keys();
    while (enum2.hasMoreElements()) {
        String currentelement = (String) enum2.nextElement();
        String originalpattern = (String) newroots.get(currentelement);
        
        ProcessResult result = processElement(currentelement, originalpattern, baseFTPFile);
        if (!result.isOK) {
            continue;
        }
        
        if (shouldSkipSymlink(result.traversesSymlinks)) {
            continue;
        }
        
        handleFileOrDirectory(result, originalpattern);
    }
}

private ProcessResult processElement(String currentelement, String originalpattern, 
                                   AntFTPFile baseFTPFile) {
    ProcessResult result = new ProcessResult();
    AntFTPFile myfile = new AntFTPFile(baseFTPFile, currentelement);
    
    if (!myfile.exists()) {
        result.isOK = false;
        return result;
    }
    
    result.myfile = myfile;
    forceRemoteSensitivityCheck();
    
    if (remoteSensitivityChecked && remoteSystemCaseSensitive && isFollowSymlinks()) {
        result.path = myfile.getFastRelativePath();
        result.currentelement = result.path.replace(remoteFileSep.charAt(0), File.separatorChar);
    } else {
        try {
            result.path = myfile.getRelativePath();
            result.traversesSymlinks = myfile.isTraverseSymlinks();
            result.currentelement = result.path.replace(remoteFileSep.charAt(0), File.separatorChar);
        } catch (IOException be) {
            throw new BuildException(be, getLocation());
        } catch (BuildException be) {
            result.isOK = false;
        }
    }
    
    result.isOK = true;
    return result;
}

private boolean shouldSkipSymlink(boolean traversesSymlinks) {
    return !isFollowSymlinks() && traversesSymlinks;
}

private void handleFileOrDirectory(ProcessResult result, String originalpattern) {
    if (result.myfile.isDirectory()) {
        handleDirectory(result, originalpattern);
    } else {
        handleFile(result, originalpattern);
    }
}

private void handleDirectory(ProcessResult result, String originalpattern) {
    if (isIncluded(result.currentelement) && result.currentelement.length() > 0) {
        accountForIncludedDir(result.currentelement, result.myfile, true);
    } else {
        String elementPath = adjustDirectoryPath(result.currentelement);
        scandir(result.myfile.getAbsolutePath(), elementPath, true);
    }
}

private String adjustDirectoryPath(String currentelement) {
    if (currentelement.length() > 0) {
        if (currentelement.charAt(currentelement.length() - 1) != File.separatorChar) {
            return currentelement + File.separatorChar;
        }
    }
    return currentelement;
}

private void handleFile(ProcessResult result, String originalpattern) {
    if (isCaseSensitive && originalpattern.equals(result.currentelement)) {
        accountForIncludedFile(result.currentelement);
    } else if (!isCaseSensitive && originalpattern.equalsIgnoreCase(result.currentelement)) {
        accountForIncludedFile(result.currentelement);
    }
}

private static class ProcessResult {
    boolean isOK = true;
    AntFTPFile myfile;
    String path;
    String currentelement;
    boolean traversesSymlinks = false;
}