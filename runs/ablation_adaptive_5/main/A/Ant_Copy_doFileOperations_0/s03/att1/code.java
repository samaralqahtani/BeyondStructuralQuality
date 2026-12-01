protected void doFileOperations() {
    copyFiles();

    if (includeEmpty) {
        createEmptyDirectories();
    }
}

private void copyFiles() {
    if (fileCopyMap.isEmpty()) {
        return;
    }

    log("Copying " + fileCopyMap.size()
        + " file" + pluralSuffix(fileCopyMap.size())
        + " to " + destDir.getAbsolutePath());

    for (Enumeration<?> files = fileCopyMap.keys(); files.hasMoreElements();) {
        String source = (String) files.nextElement();
        String[] destinations = (String[]) fileCopyMap.get(source);

        for (String destination : destinations) {
            copyFile(source, destination);
        }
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
            getForce()
        );
    } catch (IOException exception) {
        handleCopyFailure(source, destination, exception);
    }
}

private FilterSetCollection createExecutionFilters() {
    FilterSetCollection executionFilters = new FilterSetCollection();

    if (filtering) {
        executionFilters.addFilterSet(getProject().getGlobalFilterSet());
    }

    for (Enumeration<?> filters = filterSets.elements();
         filters.hasMoreElements();) {
        executionFilters.addFilterSet((FilterSet) filters.nextElement());
    }

    return executionFilters;
}

private void handleCopyFailure(
    String source,
    String destination,
    IOException exception
) {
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
    int createdCount = 0;

    for (Enumeration<?> entries = dirCopyMap.elements();
         entries.hasMoreElements();) {
        String[] directories = (String[]) entries.nextElement();

        for (String directory : directories) {
            if (createDirectory(new File(directory))) {
                createdCount++;
            }
        }
    }

    logCreatedDirectories(createdCount);
}

private boolean createDirectory(File directory) {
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

private void logCreatedDirectories(int createdCount) {
    if (createdCount == 0) {
        return;
    }

    log("Copied " + dirCopyMap.size()
        + " empty director" + directorySuffix(dirCopyMap.size())
        + " to " + createdCount
        + " empty director" + directorySuffix(createdCount)
        + " under " + destDir.getAbsolutePath());
}

private String pluralSuffix(int count) {
    return count == 1 ? "" : "s";
}

private String directorySuffix(int count) {
    return count == 1 ? "y" : "ies";
}