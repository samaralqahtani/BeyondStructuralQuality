private void checkIncludePatterns() {
    Hashtable newroots = new Hashtable();
    
    // put in the newroots vector the include patterns without wildcard tokens
    for (int icounter = 0; icounter < includes.length; icounter++) {
        String newpattern = SelectorUtils.rtrimWildcardTokens(includes[icounter]);
        newroots.put(newpattern, includes[icounter]);
    }
    
    if (remotedir == null) {
        try {
            remotedir = ftp.printWorkingDirectory();
        } catch (IOException e) {
            throw new BuildException("could not read current ftp directory", getLocation());
        }
    }
    
    AntFTPFile baseFTPFile = new AntFTPRootFile(ftp, remotedir);
    rootPath = baseFTPFile.getAbsolutePath();
    
    // construct it
    if (newroots.containsKey("")) {
        // we are going to scan everything anyway
        scandir(rootPath, "", true);
    } else {
        // only scan directories that can include matched files or directories
        processNonEmptyRoots(newroots, baseFTPFile);
    }
}

private void processNonEmptyRoots(Hashtable newroots, AntFTPFile baseFTPFile) {
    Enumeration enum2 = newroots.keys();
    while (enum2.hasMoreElements()) {
        String currentelement = (String) enum2.nextElement();
        String originalpattern = (String) newroots.get(currentelement);
        AntFTPFile myfile = new AntFTPFile(baseFTPFile, currentelement);
        
        if (!myfile.exists()) {
            continue;
        }
        
        PatternProcessingResult result = processPattern(myfile);
        if (!result.isOK) {
            continue;
        }
        
        currentelement = result.path.replace(remoteFileSep.charAt(0), File.separatorChar);
        
        if (!isFollowSymlinks() && result.traversesSymlinks) {
            continue;
        }
        
        if (myfile.isDirectory()) {
            handleDirectory(currentelement, myfile, originalpattern);
        } else {
            handleFile(currentelement, originalpattern, isCaseSensitive);
        }
    }
}

private static class PatternProcessingResult {
    final boolean isOK;
    final boolean traversesSymlinks;
    final String path;
    
    PatternProcessingResult(boolean isOK, boolean traversesSymlinks, String path) {
        this.isOK = isOK;
        this.traversesSymlinks = traversesSymlinks;
        this.path = path;
    }
}

private PatternProcessingResult processPattern(AntFTPFile myfile) {
    boolean isOK = true;
    boolean traversesSymlinks = false;
    String path = null;
    
    forceRemoteSensitivityCheck();
    if (remoteSensitivityChecked && remoteSystemCaseSensitive && isFollowSymlinks()) {
        // cool case, we do not need to scan all the subdirs in the relative path
        path = myfile.getFastRelativePath();
    } else {
        // may be on a case insensitive file system. We want
        // the results to show what's really on the disk, so
        // we need to double check.
        try {
            path = myfile.getRelativePath();
            traversesSymlinks = myfile.isTraverseSymlinks();
        } catch (IOException be) {
            throw new BuildException(be, getLocation());
        } catch (BuildException be) {
            isOK = false;
        }
    }
    
    return new PatternProcessingResult(isOK, traversesSymlinks, path);
}

private void handleDirectory(String currentelement, AntFTPFile myfile, String originalpattern) {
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

private void handleFile(String currentelement, String originalpattern, boolean caseSensitive) {
    if ((caseSensitive && originalpattern.equals(currentelement)) ||
        (!caseSensitive && originalpattern.equalsIgnoreCase(currentelement))) {
        accountForIncludedFile(currentelement);
    }
}