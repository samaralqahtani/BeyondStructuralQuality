private void checkIncludePatterns() {
    Hashtable<String, String> newroots = createRootsTable();
    
    ensureRemoteDirExists();
    
    AntFTPFile baseFTPFile = new AntFTPRootFile(ftp, remotedir);
    rootPath = baseFTPFile.getAbsolutePath();
    
    if (shouldScanEverything(newroots)) {
        scandir(rootPath, "", true);
    } else {
        processIncludePatterns(newroots, baseFTPFile);
    }
}

private Hashtable<String, String> createRootsTable() {
    Hashtable<String, String> newroots = new Hashtable<>();
    for (int icounter = 0; icounter < includes.length; icounter++) {
        String newpattern = SelectorUtils.rtrimWildcardTokens(includes[icounter]);
        newroots.put(newpattern, includes[icounter]);
    }
    return newroots;
}

private void ensureRemoteDirExists() {
    if (remotedir == null) {
        try {
            remotedir = ftp.printWorkingDirectory();
        } catch (IOException e) {
            throw new BuildException("could not read current ftp directory", getLocation());
        }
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
        
        AntFTPFile myfile = new AntFTPFile(baseFTPFile, currentelement);
        if (!myfile.exists()) {
            continue;
        }
        
        ProcessResult result = processFileEntry(myfile, originalpattern);
        if (!result.isOK) {
            continue;
        }
        
        handleFileOrDirectory(result, myfile, originalpattern);
    }
}

private ProcessResult processFileEntry(AntFTPFile myfile, String originalpattern) {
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

private void handleFileOrDirectory(ProcessResult result, AntFTPFile myfile, String originalpattern) {
    String currentelement = result.path.replace(remoteFileSep.charAt(0), File.separatorChar);
    
    if (!isFollowSymlinks() && result.traversesSymlinks) {
        return;
    }
    
    if (myfile.isDirectory()) {
        handleDirectory(currentelement, myfile);
    } else {
        handleFile(currentelement, originalpattern);
    }
}

private void handleDirectory(String currentelement, AntFTPFile myfile) {
    if (isIncluded(currentelement) && currentelement.length() > 0) {
        accountForIncludedDir(currentelement, myfile, true);
    } else {
        String elementWithSeparator = ensureEndsWithSeparator(currentelement);
        scandir(myfile.getAbsolutePath(), elementWithSeparator, true);
    }
}

private String ensureEndsWithSeparator(String currentelement) {
    if (currentelement.length() > 0 && 
        currentelement.charAt(currentelement.length() - 1) != File.separatorChar) {
        return currentelement + File.separatorChar;
    }
    return currentelement;
}

private void handleFile(String currentelement, String originalpattern) {
    boolean matchesCaseSensitive = isCaseSensitive && originalpattern.equals(currentelement);
    boolean matchesIgnoreCase = !isCaseSensitive && originalpattern.equalsIgnoreCase(currentelement);
    
    if (matchesCaseSensitive || matchesIgnoreCase) {
        accountForIncludedFile(currentelement);
    }
}

private static class ProcessResult {
    boolean isOK = true;
    String path = null;
    boolean traversesSymlinks = false;
}