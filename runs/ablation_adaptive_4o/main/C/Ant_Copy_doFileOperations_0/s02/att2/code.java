protected void doFileOperations() {
    copyFiles();
    if (includeEmpty) {
        copyEmptyDirectories();
    }
}

private void copyFiles() {
    if (fileCopyMap.isEmpty()) {
        return;
    }

    log("Copying " + fileCopyMap.size() + " file" + (fileCopyMap.size() == 1 ? "" : "s")
            + " to " + destDir.getAbsolutePath());

    Enumeration keys = fileCopyMap.keys();
    while (keys.hasMoreElements()) {
        String fromFile = (String) keys.nextElement();
        String[] toFiles = (String[]) fileCopyMap.get(fromFile);

        for (int i = 0; i < toFiles.length; i++) { // Replacing enhanced for-loop
            String toFile = toFiles[i];
            if (fromFile.equals(toFile)) {
                log("Skipping self-copy of " + fromFile, verbosity);
                continue;
            }
            copySingleFile(fromFile, toFile);
        }
    }
}

private void copySingleFile(String fromFile, String toFile) {
    try {
        log("Copying " + fromFile + " to " + toFile, verbosity);

        FilterSetCollection executionFilters = createExecutionFilters();
        fileUtils.copyFile(new File(fromFile), new File(toFile),
                executionFilters, filterChains, forceOverwrite,
                preserveLastModified, false, inputEncoding,
                outputEncoding, getProject(), getForce());
    } catch (IOException ioe) {
        handleCopyFailure(fromFile, toFile, ioe);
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

private void handleCopyFailure(String fromFile, String toFile, IOException ioe) {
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
    if (dirCopyMap.isEmpty()) {
        return;
    }

    int createCount = 0;
    Enumeration elements = dirCopyMap.elements();
    while (elements.hasMoreElements()) {
        String[] dirs = (String[]) elements.nextElement();
        for (int i = 0; i < dirs.length; i++) { // Replacing enhanced for-loop
            String dir = dirs[i];
            if (createDirectory(dir)) {
                createCount++;
            }
        }
    }

    if (createCount > 0) {
        log("Copied " + dirCopyMap.size() + " empty director"
                + (dirCopyMap.size() == 1 ? "y" : "ies") + " to " + createCount
                + " empty director" + (createCount == 1 ? "y" : "ies") + " under "
                + destDir.getAbsolutePath());
    }
}

private boolean createDirectory(String dirPath) {
    File dir = new File(dirPath);
    if (!dir.exists()) {
        if (!dir.mkdirs()) {
            log("Unable to create directory " + dir.getAbsolutePath(), Project.MSG_ERR);
            return false;
        }
    }
    return true;
}