protected void doFileOperations() {
    copyMappedFiles();

    if (includeEmpty) {
        createEmptyDirectories();
    }
}

private void copyMappedFiles() {
    if (fileCopyMap.isEmpty()) {
        return;
    }

    int fileCount = fileCopyMap.size();
    log("Copying " + fileCount + " file" + (fileCount == 1 ? "" : "s")
        + " to " + destDir.getAbsolutePath());

    Enumeration sources = fileCopyMap.keys();
    while (sources.hasMoreElements()) {
        String fromFile = (String) sources.nextElement();
        String[] toFiles = (String[]) fileCopyMap.get(fromFile);
        copyToDestinations(fromFile, toFiles);
    }
}

private void copyToDestinations(String fromFile, String[] toFiles) {
    for (int i = 0; i < toFiles.length; i++) {
        String toFile = toFiles[i];

        if (fromFile.equals(toFile)) {
            log("Skipping self-copy of " + fromFile, verbosity);
        } else {
            copyFileToDestination(fromFile, toFile);
        }
    }
}

private void copyFileToDestination(String fromFile, String toFile) {
    try {
        log("Copying " + fromFile + " to " + toFile, verbosity);

        fileUtils.copyFile(
            new File(fromFile),
            new File(toFile),
            createExecutionFilters(),
            filterChains,
            forceOverwrite,
            preserveLastModified,
            false,
            inputEncoding,
            outputEncoding,
            getProject(),
            getForce());
    } catch (IOException ioe) {
        handleCopyFailure(fromFile, toFile, ioe);
    }
}

private FilterSetCollection createExecutionFilters() {
    FilterSetCollection executionFilters = new FilterSetCollection();

    if (filtering) {
        executionFilters.addFilterSet(getProject().getGlobalFilterSet());
    }

    Enumeration filters = filterSets.elements();
    while (filters.hasMoreElements()) {
        executionFilters.addFilterSet((FilterSet) filters.nextElement());
    }

    return executionFilters;
}

private void handleCopyFailure(String fromFile, String toFile,
                               IOException exception) {
    String message = "Failed to copy " + fromFile + " to " + toFile
        + " due to " + getDueTo(exception);

    File targetFile = new File(toFile);
    if (targetFile.exists() && !targetFile.delete()) {
        message += " and I couldn't delete the corrupt " + toFile;
    }

    if (failonerror) {
        throw new BuildException(message, exception, getLocation());
    }

    log(message, Project.MSG_ERR);
}

private void createEmptyDirectories() {
    int createCount = 0;
    Enumeration directoryGroups = dirCopyMap.elements();

    while (directoryGroups.hasMoreElements()) {
        String[] directories = (String[]) directoryGroups.nextElement();
        createCount += createDirectories(directories);
    }

    if (createCount > 0) {
        logEmptyDirectorySummary(createCount);
    }
}

private int createDirectories(String[] directories) {
    int createCount = 0;

    for (int i = 0; i < directories.length; i++) {
        File directory = new File(directories[i]);

        if (!directory.exists()) {
            if (directory.mkdirs()) {
                createCount++;
            } else {
                log("Unable to create directory "
                    + directory.getAbsolutePath(), Project.MSG_ERR);
            }
        }
    }

    return createCount;
}

private void logEmptyDirectorySummary(int createCount) {
    int sourceCount = dirCopyMap.size();

    log("Copied " + sourceCount
        + " empty director" + (sourceCount == 1 ? "y" : "ies")
        + " to " + createCount
        + " empty director" + (createCount == 1 ? "y" : "ies")
        + " under " + destDir.getAbsolutePath());
}