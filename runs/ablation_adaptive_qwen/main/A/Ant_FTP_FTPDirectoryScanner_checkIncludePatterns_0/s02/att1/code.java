private void checkIncludePatterns() {
    Hashtable<String, String> newroots = createIncludePatternRoots();
    
    if (remotedir == null) {
        initializeRemoteDirectory();
    }
    
    AntFTPFile baseFTPFile = new AntFTPRootFile(ftp, remotedir);
    rootPath = baseFTPFile.getAbsolutePath();
    
    if (shouldScanEverything(newroots)) {
        scanAllDirectories(baseFTPFile);
    } else {
        processIncludePatterns(newroots, baseFTPFile);
    }
}

private Hashtable<String, String> createIncludePatternRoots() {
    Hashtable<String, String> newroots = new Hashtable<>();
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

private boolean shouldScanEverything(Hashtable<String, String> newroots) {
    return newroots.containsKey("");
}

private void scanAllDirectories(AntFTPFile baseFTPFile) {
    scandir(rootPath, "", true);
}

private void processIncludePatterns(Hashtable<String, String> newroots, AntFTPFile baseFTPFile) {
    Enumeration<String> enum2 = newroots.keys();
    while (enum2.hasMoreElements()) {
        String currentelement = enum2.nextElement();
        String originalpattern = newroots.get(currentelement);
        
        processSinglePattern(currentelement, originalpattern, baseFTPFile);
    }
}

private void processSinglePattern(String currentelement, String originalpattern, AntFTPFile baseFTPFile) {
    AntFTPFile myfile = new AntFTPFile(baseFTPFile, currentelement);
    
    PatternProcessingResult result = validateAndProcessPattern(myfile);
    
    if (result.isValid) {
        handleValidPattern(result, myfile, originalpattern);
    }
}

private PatternProcessingResult validateAndProcessPattern(AntFTPFile myfile) {
    PatternProcessingResult result = new PatternProcessingResult();
    
    if (!myfile.exists()) {
        result.isValid = false;
        return result;
    }
    
    forceRemoteSensitivityCheck();
    
    if (remoteSensitivityChecked && remoteSystemCaseSensitive && isFollowSymlinks()) {
        result.path = myfile.getFastRelativePath();
        result.isValid = true;
    } else {
        try {
            result.path = myfile.getRelativePath();
            result.traversesSymlinks = myfile.isTraverseSymlinks();
            result.isValid = true;
        } catch (IOException be) {
            throw new BuildException(be, getLocation());
        } catch (BuildException be) {
            result.isValid = false;
        }
    }
    
    return result;
}

private void handleValidPattern(PatternProcessingResult result, AntFTPFile myfile, String originalpattern) {
    String currentelement = result.path.replace(remoteFileSep.charAt(0), File.separatorChar);
    
    if (shouldSkipSymlink(result, currentelement)) {
        return;
    }
    
    if (myfile.isDirectory()) {
        processDirectoryPattern(currentelement, myfile);
    } else {
        processFilePattern(currentelement, originalpattern);
    }
}

private boolean shouldSkipSymlink(PatternProcessingResult result, String currentelement) {
    return !isFollowSymlinks() && result.traversesSymlinks;
}

private void processDirectoryPattern(String currentelement, AntFTPFile myfile) {
    if (isIncluded(currentelement) && currentelement.length() > 0) {
        accountForIncludedDir(currentelement, myfile, true);
    } else {
        String elementWithSeparator = ensureEndsWithSeparator(currentelement);
        scandir(myfile.getAbsolutePath(), elementWithSeparator, true);
    }
}

private String ensureEndsWithSeparator(String currentelement) {
    if (currentelement.length() > 0) {
        if (currentelement.charAt(currentelement.length() - 1) != File.separatorChar) {
            return currentelement + File.separatorChar;
        }
    }
    return currentelement;
}

private void processFilePattern(String currentelement, String originalpattern) {
    if ((isCaseSensitive && originalpattern.equals(currentelement)) ||
        (!isCaseSensitive && originalpattern.equalsIgnoreCase(currentelement))) {
        accountForIncludedFile(currentelement);
    }
}

private static class PatternProcessingResult {
    boolean isValid = true;
    String path = null;
    boolean traversesSymlinks = false;
}