private void checkIncludePatterns() {
    Hashtable newroots = createIncludePatternMap();
    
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

private boolean shouldScanAllDirectories(Hashtable newroots) {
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
        
        ProcessResult result = processFileOrDirectory(myfile, originalpattern);
        if (!result.isOK) {
            continue;
        }
        
        if (shouldSkipSymlink(result, myfile)) {
            continue;
        }
        
        currentelement = result.path.replace(remoteFileSep.charAt(0), File.separatorChar);
        
        if (myfile.isDirectory()) {
            processDirectory(currentelement, myfile);
        } else {
            processFile(currentelement, originalpattern);
        }
    }
}

private ProcessResult processFileOrDirectory(AntFTPFile myfile, String originalpattern) {
    ProcessResult result = new ProcessResult();
    
    forceRemoteSensitivityCheck();
    
    if (remoteSensitivityChecked && remoteSystemCaseSensitive && isFollowSymlinks()) {
        result.path = myfile.getFastRelativePath();
        result.isOK = true;
    } else {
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
    
    return result;
}

private boolean shouldSkipSymlink(ProcessResult result, AntFTPFile myfile) {
    return !isFollowSymlinks() && result.traversesSymlinks;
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
    if (isCaseSensitive && originalpattern.equals(currentelement)) {
        accountForIncludedFile(currentelement);
    } else if (!isCaseSensitive && originalpattern.equalsIgnoreCase(currentelement)) {
        accountForIncludedFile(currentelement);
    }
}

private static class ProcessResult {
    boolean isOK = false;
    String path = null;
    boolean traversesSymlinks = false;
}