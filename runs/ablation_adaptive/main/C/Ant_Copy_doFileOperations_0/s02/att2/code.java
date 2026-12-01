protected void doFileOperations() {
    int fileCount = fileCopyMap.size();
    if (fileCount > 0) {
        log(getFileCopyMessage(fileCount, destDir.getAbsolutePath()));
        Enumeration e = fileCopyMap.keys();
        while (e.hasMoreElements()) {
            String fromFile = (String) e.nextElement();
            String[] toFiles = (String[]) fileCopyMap.get(fromFile);
            copyFiles(fromFile, toFiles);
        }
    }
    if (includeEmpty) {
        copyEmptyDirectories();
    }
}

private void copyFiles(String fromFile, String[] toFiles) {
    for (int i = 0; i < toFiles.length; i++) {
        String toFile = toFiles[i];
        if (fromFile.equals(toFile)) {
            log("Skipping self-copy of " + fromFile, verbosity);
            continue;
        }
        try {
            log("Copying " + fromFile + " to " + toFile, verbosity);
            FilterSetCollection executionFilters = createExecutionFilters();
            fileUtils.copyFile(new File(fromFile), new File(toFile),
                    executionFilters, filterChains, forceOverwrite,
                    preserveLastModified, false, inputEncoding,
                    outputEncoding, getProject(), getForce());
        } catch (IOException ioe) {
            handleCopyException(fromFile, toFile, ioe);
        }
    }
}

private FilterSetCollection createExecutionFilters() {
    FilterSetCollection executionFilters = new FilterSetCollection();
    if (filtering) {
        executionFilters.addFilterSet(getProject().getGlobalFilterSet());
    }
    for (Enumeration filterEnum = filterSets.elements(); filterEnum.hasMoreElements();) {
        executionFilters.addFilterSet((FilterSet) filterEnum.nextElement());
    }
    return executionFilters;
}

private void handleCopyException(String fromFile, String toFile, IOException ioe) {
    String msg = "Failed to copy " + fromFile + " to " + toFile + " due to " + getDueTo(ioe);
    File targetFile = new File(toFile);
    if (targetFile.exists() && !targetFile.delete()) {
        msg += " and I couldn't delete the corrupt " + toFile;
    }
    if (failonerror) {
        throw new BuildException(msg, ioe, getLocation());
    }
    log(msg, Project.MSG_ERR);
}

private void copyEmptyDirectories() {
    Enumeration e = dirCopyMap.elements();
    int createCount = 0;
    while (e.hasMoreElements()) {
        String[] dirs = (String[]) e.nextElement();
        for (int i = 0; i < dirs.length; i++) {
            String dir = dirs[i];
            File d = new File(dir);
            if (!d.exists() && d.mkdirs()) {
                createCount++;
            } else {
                log("Unable to create directory " + d.getAbsolutePath(), Project.MSG_ERR);
            }
        }
    }
    if (createCount > 0) {
        log(getDirectoryCopyMessage(dirCopyMap.size(), createCount, destDir.getAbsolutePath()));
    }
}

private String getFileCopyMessage(int fileCount, String destDir) {
    return "Copying " + fileCount + " file" + (fileCount == 1 ? "" : "s") + " to " + destDir;
}

private String getDirectoryCopyMessage(int dirCount, int createCount, String destDir) {
    return "Copied " + dirCount + " empty director" + (dirCount == 1 ? "y" : "ies") + " to " + createCount
            + " empty director" + (createCount == 1 ? "y" : "ies") + " under " + destDir;
}