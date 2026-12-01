protected void doFileOperations() {
    copyMappedFiles();

    if (includeEmpty) {
        createMappedDirectories();
    }
}

private void copyMappedFiles() {
    if (fileCopyMap.isEmpty()) {
        return;
    }

    int fileCount = fileCopyMap.size();
    log("Copying " + fileCount
        + " file" + (fileCount == 1 ? "" : "s")
        + " to " + destDir.getAbsolutePath());

    for (Enumeration files = fileCopyMap.keys(); files.hasMoreElements();) {
        String source = (String) files.nextElement();
        String[] destinations = (String[]) fileCopyMap.get(source);

        for (int i = 0; i < destinations.length; i++) {
            copyFileEntry(source, destinations[i]);
        }
    }
}

private void copyFileEntry(String source, String destination) {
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

    for (Enumeration filters = filterSets.elements();
         filters.hasMoreElements();) {
        executionFilters.addFilterSet((FilterSet) filters.nextElement());
    }

    return executionFilters;
}

private void handleCopyFailure(String source,
                               String destination,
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

private void createMappedDirectories() {
    int createdCount = 0;

    for (Enumeration mappings = dirCopyMap.elements();
         mappings.hasMoreElements();) {
        String[] directories = (String[]) mappings.nextElement();

        for (int i = 0; i < directories.length; i++) {
            if (createDirectory(directories[i])) {
                createdCount++;
            }
        }
    }

    if (createdCount > 0) {
        logDirectoryCopySummary(createdCount);
    }
}

private boolean createDirectory(String path) {
    File directory = new File(path);

    if (directory.exists()) {
        return false;
    }

    if (directory.mkdirs()) {
        return true;
    }

    log("Unable to create directory " + directory.getAbsolutePath(),
        Project.MSG_ERR);
    return false;
}

private void logDirectoryCopySummary(int createdCount) {
    int mappedCount = dirCopyMap.size();

    log("Copied " + mappedCount
        + " empty director" + (mappedCount == 1 ? "y" : "ies")
        + " to " + createdCount
        + " empty director" + (createdCount == 1 ? "y" : "ies")
        + " under " + destDir.getAbsolutePath());
}