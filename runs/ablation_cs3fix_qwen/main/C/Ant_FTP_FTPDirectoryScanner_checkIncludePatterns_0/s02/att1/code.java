private void checkIncludePatterns() {
    Hashtable newroots = createIncludePatternRoots();
    
    if (remotedir == null) {
        initializeRemoteDirectory();
    }
    
    AntFTPFile baseFTPFile = new AntFTPRootFile(ftp, remotedir);
    rootPath = baseFTPFile.getAbsolutePath();
    
    if (shouldScanAll(newroots)) {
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
        
        ProcessResult result = processFileExistence(myfile);
        if (!result.isOK) {
            continue;
        }
        
        currentelement = result.path.replace(remoteFileSep.charAt(0), File.separatorChar);
        
        if (shouldSkipSymlink(result, myfile)) {
            continue;
        }
        
        if (myfile.isDirectory()) {
            processDirectoryElement(currentelement, myfile, originalpattern);
        } else {
            processFileElement(currentelement, originalpattern);
        }
    }
}

private ProcessResult processFileExistence(AntFTPFile myfile) {
    ProcessResult result = new ProcessResult();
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
    
    return result;
}

private boolean shouldSkipSymlink(ProcessResult result, AntFTPFile myfile) {
    return !isFollowSymlinks() && result.traversesSymlinks;
}

private void processDirectoryElement(String currentelement, AntFTPFile myfile, String originalpattern) {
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

private void processFileElement(String currentelement, String originalpattern) {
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