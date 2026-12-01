protected void doFileOperations() {
    copyFiles();
    createEmptyDirectories();
}

private void copyFiles() {
    if (fileCopyMap.size() == 0) {
        return;
    }
    
    log("Copying " + fileCopyMap.size()
        + " file" + (fileCopyMap.size() == 1 ? "" : "s")
        + " to " + destDir.getAbsolutePath());

    Enumeration e = fileCopyMap.keys();
    while (e.hasMoreElements()) {
        String fromFile = (String) e.nextElement();
        String[] toFiles = (String[]) fileCopyMap.get(fromFile);
        copyFileToTargets(fromFile, toFiles);
    }
}

private void copyFileToTargets(String fromFile, String[] toFiles) {
    for (String toFile : toFiles) {
        if (fromFile.equals(toFile)) {
            log("Skipping self-copy of " + fromFile, verbosity);
            continue;
        }
        
        try {
            copySingleFile(fromFile, toFile);
        } catch (IOException ioe) {
            handleCopyError(fromFile, toFile, ioe);
        }
    }
}

private void copySingleFile(String fromFile, String toFile) throws IOException {
    log("Copying " + fromFile + " to " + toFile, verbosity);

    FilterSetCollection executionFilters = createFilterSetCollection();
    fileUtils.copyFile(new File(fromFile), new File(toFile),
                       executionFilters,
                       filterChains, forceOverwrite,
                       preserveLastModified,
                        false, inputEncoding,
                       outputEncoding, getProject(),
                       getForce());
}

private FilterSetCollection createFilterSetCollection() {
    FilterSetCollection executionFilters = new FilterSetCollection();
    
    if (filtering) {
        executionFilters.addFilterSet(getProject().getGlobalFilterSet());
    }
    
    for (Enumeration filterEnum = filterSets.elements(); filterEnum.hasMoreElements();) {
        executionFilters.addFilterSet((FilterSet) filterEnum.nextElement());
    }
    
    return executionFilters;
}

private void handleCopyError(String fromFile, String toFile, IOException ioe) {
    String msg = "Failed to copy " + fromFile + " to " + toFile
        + " due to " + getDueTo(ioe);
    File targetFile = new File(toFile);
    
    if (targetFile.exists() && !targetFile.delete()) {
        msg += " and I couldn't delete the corrupt " + toFile;
    }
    
    if (failonerror) {
        throw new BuildException(msg, ioe, getLocation());
    }
    
    log(msg, Project.MSG_ERR);
}

private void createEmptyDirectories() {
    if (!includeEmpty) {
        return;
    }
    
    int createCount = 0;
    Enumeration e = dirCopyMap.elements();
    
    while (e.hasMoreElements()) {
        String[] dirs = (String[]) e.nextElement();
        createCount += createDirectories(dirs);
    }
    
    if (createCount > 0) {
        logCreationSummary(createCount);
    }
}

private int createDirectories(String[] dirs) {
    int created = 0;
    
    for (String dirPath : dirs) {
        File dir = new File(dirPath);
        if (!dir.exists()) {
            if (dir.mkdirs()) {
                created++;
            } else {
                log("Unable to create directory " + dir.getAbsolutePath(), 
                    Project.MSG_ERR);
            }
        }
    }
    
    return created;
}

private void logCreationSummary(int createCount) {
    log("Copied " + dirCopyMap.size()
        + " empty director" + (dirCopyMap.size() == 1 ? "y" : "ies")
        + " to " + createCount
        + " empty director" + (createCount == 1 ? "y" : "ies") 
        + " under " + destDir.getAbsolutePath());
}