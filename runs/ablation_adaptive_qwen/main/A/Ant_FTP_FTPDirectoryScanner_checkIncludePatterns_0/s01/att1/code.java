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
    PatternProcessingResult result = validateAndProcessFile(myfile, originalpattern);
    
    if (result.isOK) {
        String processedElement = result.path.replace(remoteFileSep.charAt(0), File.separatorChar);
        if (shouldSkipDueToSymlinks(myfile, processedElement)) {
            return;
        }
        
        handleFileOrDirectory(myfile, processedElement, originalpattern);
    }
}

private PatternProcessingResult validateAndProcessFile(AntFTPFile myfile, String originalpattern) {
    PatternProcessingResult result = new PatternProcessingResult();
    
    if (!myfile.exists()) {
        result.isOK = false;
        return result;
    }
    
    forceRemoteSensitivityCheck();
    result = getFileRelativePath(myfile);
    
    return result;
}

private PatternProcessingResult getFileRelativePath(AntFTPFile myfile) {
    PatternProcessingResult result = new PatternProcessingResult();
    result.isOK = true;
    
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

private boolean shouldSkipDueToSymlinks(AntFTPFile myfile, String processedElement) {
    return !isFollowSymlinks() && myfile.isTraverseSymlinks();
}

private void handleFileOrDirectory(AntFTPFile myfile, String currentelement, String originalpattern) {
    if (myfile.isDirectory()) {
        handleDirectory(myfile, currentelement);
    } else {
        handleFile(myfile, currentelement, originalpattern);
    }
}

private void handleDirectory(AntFTPFile myfile, String currentelement) {
    if (isIncluded(currentelement) && currentelement.length() > 0) {
        accountForIncludedDir(currentelement, myfile, true);
    } else {
        String elementWithSeparator = ensureEndsWithSeparator(currentelement);
        scandir(myfile.getAbsolutePath(), elementWithSeparator, true);
    }
}

private void handleFile(AntFTPFile myfile, String currentelement, String originalpattern) {
    if ((isCaseSensitive && originalpattern.equals(currentelement)) ||
        (!isCaseSensitive && originalpattern.equalsIgnoreCase(currentelement))) {
        accountForIncludedFile(currentelement);
    }
}

private String ensureEndsWithSeparator(String path) {
    if (path.length() > 0 && path.charAt(path.length() - 1) != File.separatorChar) {
        return path + File.separatorChar;
    }
    return path;
}

private static class PatternProcessingResult {
    boolean isOK = true;
    String path = null;
    boolean traversesSymlinks = false;
}