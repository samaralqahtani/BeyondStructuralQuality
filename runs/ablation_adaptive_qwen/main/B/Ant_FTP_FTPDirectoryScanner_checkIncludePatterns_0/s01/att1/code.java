private void checkIncludePatterns() {
    Hashtable newroots = createNewRoots();
    
    if (remotedir == null) {
        initializeRemoteDir();
    }
    
    AntFTPFile baseFTPFile = new AntFTPRootFile(ftp, remotedir);
    rootPath = baseFTPFile.getAbsolutePath();
    
    if (shouldScanAll()) {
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

private boolean shouldScanAll() {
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
        
        if (shouldSkipSymlink(result.traversesSymlinks)) {
            continue;
        }
        
        handleFileOrDirectory(result, originalpattern);
    }
}

private ProcessPatternResult processPattern(String currentelement, String originalpattern, 
                                           AntFTPFile baseFTPFile) {
    ProcessPatternResult result = new ProcessPatternResult();
    AntFTPFile myfile = new AntFTPFile(baseFTPFile, currentelement);
    
    if (!myfile.exists()) {
        result.isOK = false;
        return result;
    }
    
    return processExistingFile(myfile, currentelement, originalpattern);
}

private ProcessPatternResult processExistingFile(AntFTPFile myfile, String currentelement,
                                                String originalpattern) {
    ProcessPatternResult result = new ProcessPatternResult();
    result.isOK = true;
    forceRemoteSensitivityCheck();
    
    if (remoteSensitivityChecked && remoteSystemCaseSensitive && isFollowSymlinks()) {
        result.path = myfile.getFastRelativePath();
    } else {
        try {
            result.path = myfile.getRelativePath();
            result.traversesSymlinks = myfile.isTraverseSymlinks();
        } catch (IOException be) {
            throw new BuildException(be, getLocation());
        } catch (BuildException be) {
            result.isOK = false;
        }
    }
    
    if (result.isOK) {
        result.currentelement = result.path.replace(remoteFileSep.charAt(0), File.separatorChar);
    }
    
    return result;
}

private boolean shouldSkipSymlink(boolean traversesSymlinks) {
    return !isFollowSymlinks() && traversesSymlinks;
}

private void handleFileOrDirectory(ProcessPatternResult result, String originalpattern) {
    if (result.myfile.isDirectory()) {
        handleDirectory(result, originalpattern);
    } else {
        handleFile(result, originalpattern);
    }
}

private void handleDirectory(ProcessPatternResult result, String originalpattern) {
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
            currentelement = currentelement + File.separatorChar;
        }
    }
    return currentelement;
}

private void handleFile(ProcessPatternResult result, String originalpattern) {
    if (isCaseSensitive && originalpattern.equals(result.currentelement)) {
        accountForIncludedFile(result.currentelement);
    } else if (!isCaseSensitive && originalpattern.equalsIgnoreCase(result.currentelement)) {
        accountForIncludedFile(result.currentelement);
    }
}

private static class ProcessPatternResult {
    boolean isOK = true;
    boolean traversesSymlinks = false;
    String path;
    String currentelement;
    AntFTPFile myfile;
}