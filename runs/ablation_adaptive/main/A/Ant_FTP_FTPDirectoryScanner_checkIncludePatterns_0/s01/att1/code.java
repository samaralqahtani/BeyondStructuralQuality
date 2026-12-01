private void checkIncludePatterns() {
    Map<String, String> newroots = getNewRoots();
    setRemoteDir();
    AntFTPFile baseFTPFile = new AntFTPRootFile(ftp, remotedir);
    rootPath = baseFTPFile.getAbsolutePath();

    if (newroots.containsKey("")) {
        scandir(rootPath, "", true);
    } else {
        scanDirectories(newroots, baseFTPFile);
    }
}

private Map<String, String> getNewRoots() {
    Map<String, String> newroots = new HashMap<>();
    for (String include : includes) {
        String newpattern = SelectorUtils.rtrimWildcardTokens(include);
        newroots.put(newpattern, include);
    }
    return newroots;
}

private void setRemoteDir() {
    if (remotedir == null) {
        try {
            remotedir = ftp.printWorkingDirectory();
        } catch (IOException e) {
            throw new BuildException("could not read current ftp directory", getLocation());
        }
    }
}

private void scanDirectories(Map<String, String> newroots, AntFTPFile baseFTPFile) {
    for (Map.Entry<String, String> entry : newroots.entrySet()) {
        String currentelement = entry.getKey();
        String originalpattern = entry.getValue();
        AntFTPFile myfile = new AntFTPFile(baseFTPFile, currentelement);
        String path = getPath(myfile);

        if (path != null) {
            currentelement = path.replace(remoteFileSep.charAt(0), File.separatorChar);
            processFile(myfile, currentelement, originalpattern);
        }
    }
}

private String getPath(AntFTPFile myfile) {
    if (!myfile.exists()) {
        return null;
    }
    forceRemoteSensitivityCheck();
    if (remoteSensitivityChecked && remoteSystemCaseSensitive && isFollowSymlinks()) {
        return myfile.getFastRelativePath();
    } else {
        try {
            return myfile.getRelativePath();
        } catch (IOException | BuildException e) {
            throw new BuildException(e, getLocation());
        }
    }
}

private void processFile(AntFTPFile myfile, String currentelement, String originalpattern) {
    if (!isFollowSymlinks() && myfile.isTraverseSymlinks()) {
        return;
    }

    if (myfile.isDirectory()) {
        processDirectory(myfile, currentelement);
    } else {
        processNonDirectory(currentelement, originalpattern);
    }
}

private void processDirectory(AntFTPFile myfile, String currentelement) {
    if (isIncluded(currentelement) && currentelement.length() > 0) {
        accountForIncludedDir(currentelement, myfile, true);
    } else {
        if (currentelement.length() > 0 && currentelement.charAt(currentelement.length() - 1) != File.separatorChar) {
            currentelement += File.separatorChar;
        }
        scandir(myfile.getAbsolutePath(), currentelement, true);
    }
}

private void processNonDirectory(String currentelement, String originalpattern) {
    if ((isCaseSensitive && originalpattern.equals(currentelement)) || (!isCaseSensitive && originalpattern.equalsIgnoreCase(currentelement))) {
        accountForIncludedFile(currentelement);
    }
}