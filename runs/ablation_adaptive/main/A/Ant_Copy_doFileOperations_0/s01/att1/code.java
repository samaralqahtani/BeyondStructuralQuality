protected void doFileOperations() {
    if (fileCopyMap.size() > 0) {
        logFileCopy();
        copyFiles();
    }
    if (includeEmpty) {
        createDirectories();
    }
}

private void logFileCopy() {
    log("Copying " + fileCopyMap.size()
            + " file" + (fileCopyMap.size() == 1 ? "" : "s")
            + " to " + destDir.getAbsolutePath());
}

private void copyFiles() {
    for (Map.Entry<String, String[]> entry : fileCopyMap.entrySet()) {
        String fromFile = entry.getKey();
        String[] toFiles = entry.getValue();

        for (String toFile : toFiles) {
            if (!fromFile.equals(toFile)) {
                copyFile(fromFile, toFile);
            } else {
                log("Skipping self-copy of " + fromFile, verbosity);
            }
        }
    }
}

private void copyFile(String fromFile, String toFile) {
    try {
        log("Copying " + fromFile + " to " + toFile, verbosity);
        FilterSetCollection executionFilters = createExecutionFilters();
        fileUtils.copyFile(new File(fromFile), new File(toFile),
                executionFilters,
                filterChains, forceOverwrite,
                preserveLastModified,
                /* append: */ false, inputEncoding,
                outputEncoding, getProject(),
                getForce());
    } catch (IOException ioe) {
        handleIOException(fromFile, toFile, ioe);
    }
}

private FilterSetCollection createExecutionFilters() {
    FilterSetCollection executionFilters = new FilterSetCollection();
    if (filtering) {
        executionFilters.addFilterSet(getProject().getGlobalFilterSet());
    }
    for (FilterSet filterSet : filterSets) {
        executionFilters.addFilterSet(filterSet);
    }
    return executionFilters;
}

private void handleIOException(String fromFile, String toFile, IOException ioe) {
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

private void createDirectories() {
    int createCount = 0;
    for (String[] dirs : dirCopyMap.values()) {
        for (String dir : dirs) {
            File d = new File(dir);
            if (!d.exists() && d.mkdirs()) {
                createCount++;
            } else {
                log("Unable to create directory " + d.getAbsolutePath(), Project.MSG_ERR);
            }
        }
    }
    logDirectoryCreation(createCount);
}

private void logDirectoryCreation(int createCount) {
    if (createCount > 0) {
        log("Copied " + dirCopyMap.size()
                + " empty director"
                + (dirCopyMap.size() == 1 ? "y" : "ies")
                + " to " + createCount
                + " empty director"
                + (createCount == 1 ? "y" : "ies") + " under "
                + destDir.getAbsolutePath());
    }
}