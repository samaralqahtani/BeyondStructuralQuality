private void checkIncludePatterns() {
    Hashtable<String, String> newroots = createRootsTable();
    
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

private Hashtable<String, String> createRootsTable() {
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
    
    if (!myfile.exists()) {
        return;
    }
    
    forceRemoteSensitivityCheck();
    PathResult pathResult = getPathForResult(myfile);
    
    if (!pathResult.isOK) {
        return;
    }
    
    if (!isFollowSymlinks() && pathResult.traversesSymlinks) {
        return;
    }
    
    String processedElement = pathResult.path.replace(remoteFileSep.charAt(0), File.separatorChar);
    
    if (myfile.isDirectory()) {
        processDirectory(processedElement, myfile);
    } else {
        processFile(processedElement, originalpattern);
    }
}

private PathResult getPathForResult(AntFTPFile myfile) {
    PathResult result = new PathResult();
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

private void processDirectory(String currentelement, AntFTPFile myfile) {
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

private void processFile(String currentelement, String originalpattern) {
    if ((isCaseSensitive && originalpattern.equals(currentelement)) ||
        (!isCaseSensitive && originalpattern.equalsIgnoreCase(currentelement))) {
        accountForIncludedFile(currentelement);
    }
}

private static class PathResult {
    String path;
    boolean traversesSymlinks = false;
    boolean isOK = true;
}