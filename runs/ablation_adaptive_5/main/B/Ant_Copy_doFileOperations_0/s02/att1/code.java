protected void doFileOperations() {
    copyFiles();
    if (includeEmpty) {
        createEmptyDirectories();
    }
}

private void copyFiles() {
    int fileCount = fileCopyMap.size();
    if (fileCount == 0) {
        return;
    }

    log("Copying " + fileCount + " file" + pluralSuffix(fileCount)
        + " to " + destDir.getAbsolutePath());

    Enumeration sources = fileCopyMap.keys();
    while (sources.hasMoreElements()) {
        String source = (String) sources.nextElement();
        copyFileToDestinations(
            source, (String[]) fileCopyMap.get(source));
    }
}

private void copyFileToDestinations(String source, String[] destinations) {
    for (int i = 0; i < destinations.length; i++) {
        copyFile(source, destinations[i]);
    }
}

private void copyFile(String source, String destination) {
    if (source.equals(destination)) {
        log("Skipping self-copy of " + source, verbosity);
        return;
    }

    try {
        log("Copying " + source + " to " + destination, verbosity);
        fileUtils.copyFile(
            new File(source),
            new File(destination),
            createExecutionFilters(),
            filterChains,
            forceOverwrite,
            preserveLastModified,
            false,
            inputEncoding,
            outputEncoding,
            getProject(),
            getForce());
    } catch (IOException exception) {
        handleCopyFailure(source, destination, exception);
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

private void handleCopyFailure(String source, String destination,
                               IOException exception) {
    String message = "Failed to copy " + source + " to " + destination
        + " due to " + getDueTo(exception);

    File target = new File(destination);
    if (target.exists() && !target.delete()) {
        message += " and I couldn't delete the corrupt " + destination;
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
        + " empty director" + directorySuffix(sourceCount)
        + " to " + createCount
        + " empty director" + directorySuffix(createCount)
        + " under " + destDir.getAbsolutePath());
}

private String pluralSuffix(int count) {
    return count == 1 ? "" : "s";
}

private String directorySuffix(int count) {
    return count == 1 ? "y" : "ies";
}