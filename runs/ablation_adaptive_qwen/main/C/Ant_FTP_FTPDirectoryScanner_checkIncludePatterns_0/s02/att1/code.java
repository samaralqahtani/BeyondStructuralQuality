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
        
        AntFTPFile myfile = new AntFTPFile(baseFTPFile, currentelement);
        if (!myfile.exists()) {
            continue;
        }
        
        IncludePatternProcessor processor = new IncludePatternProcessor(myfile, originalpattern);
        processor.processPattern();
        
        if (processor.shouldContinueProcessing()) {
            handleFileOrDirectory(processor, myfile);
        }
    }
}

private class IncludePatternProcessor {
    private AntFTPFile file;
    private String originalPattern;
    private boolean isOK = true;
    private boolean traversesSymlinks = false;
    private String path = null;
    
    public IncludePatternProcessor(AntFTPFile file, String originalPattern) {
        this.file = file;
        this.originalPattern = originalPattern;
    }
    
    public void processPattern() {
        forceRemoteSensitivityCheck();
        if (remoteSensitivityChecked && remoteSystemCaseSensitive && isFollowSymlinks()) {
            path = file.getFastRelativePath();
        } else {
            try {
                path = file.getRelativePath();
                traversesSymlinks = file.isTraverseSymlinks();
            } catch (IOException be) {
                throw new BuildException(be, getLocation());
            } catch (BuildException be) {
                isOK = false;
            }
        }
    }
    
    public boolean shouldContinueProcessing() {
        return isOK;
    }
    
    public boolean shouldSkipDueToSymlinks() {
        return !isFollowSymlinks() && traversesSymlinks;
    }
    
    public String getProcessedPath() {
        return path.replace(remoteFileSep.charAt(0), File.separatorChar);
    }
    
    public String getOriginalPattern() {
        return originalPattern;
    }
    
    public AntFTPFile getFile() {
        return file;
    }
}

private void handleFileOrDirectory(IncludePatternProcessor processor, AntFTPFile myfile) {
    String currentelement = processor.getProcessedPath();
    
    if (processor.shouldSkipDueToSymlinks()) {
        return;
    }
    
    if (myfile.isDirectory()) {
        handleDirectory(currentelement, myfile);
    } else {
        handleFile(currentelement, processor.getOriginalPattern());
    }
}

private void handleDirectory(String currentelement, AntFTPFile myfile) {
    if (isIncluded(currentelement) && currentelement.length() > 0) {
        accountForIncludedDir(currentelement, myfile, true);
    } else {
        currentelement = ensureEndsWithSeparator(currentelement);
        scandir(myfile.getAbsolutePath(), currentelement, true);
    }
}

private String ensureEndsWithSeparator(String path) {
    if (path.length() > 0 && path.charAt(path.length() - 1) != File.separatorChar) {
        return path + File.separatorChar;
    }
    return path;
}

private void handleFile(String currentelement, String originalpattern) {
    if ((isCaseSensitive && originalpattern.equals(currentelement)) ||
        (!isCaseSensitive && originalpattern.equalsIgnoreCase(currentelement))) {
        accountForIncludedFile(currentelement);
    }
}