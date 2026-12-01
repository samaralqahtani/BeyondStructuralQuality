protected void doFileOperations() {
    if (fileCopyMap.size() > 0) {
        logCopyOperation();
        copyFiles();
    }
    if (includeEmpty) {
        createDirectories();
    }
}

private void logCopyOperation() {
    log("Copying " + fileCopyMap.size()
            + " file" + (fileCopyMap.size() == 1 ? "" : "s")
            + " to " + destDir.getAbsolutePath());
}

private void copyFiles() {
    Enumeration e = fileCopyMap.keys();
    while (e.hasMoreElements()) {
        String fromFile = (String) e.nextElement();
        String[] toFiles = (String[]) fileCopyMap.get(fromFile);

        for (int i = 0; i < toFiles.length; i++) {
            String toFile = toFiles[i];

            if (fromFile.equals(toFile)) {
                log("Skipping self-copy of " + fromFile, verbosity);
                continue;
            }
            copyFile(fromFile, toFile);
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
    FilterSetCollection executionFilters =
            new FilterSetCollection();
    if (filtering) {
        executionFilters
                .addFilterSet(getProject().getGlobalFilterSet());
    }
    for (Enumeration filterEnum = filterSets.elements();
         filterEnum.hasMoreElements();) {
        executionFilters
                .addFilterSet((FilterSet) filterEnum.nextElement());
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
    Enumeration e = dirCopyMap.elements();
    int createCount = 0;
    while (e.hasMoreElements()) {
        String[] dirs = (String[]) e.nextElement();
        createCount += createDirectory(dirs);
    }
    if (createCount > 0) {
        logCreatedDirectories(createCount);
    }
}

private int createDirectory(String[] dirs) {
    int createCount = 0;
    for (int i = 0; i < dirs.length; i++) {
        File d = new File(dirs[i]);
        if (!d.exists()) {
            if (!d.mkdirs()) {
                log("Unable to create directory "
                        + d.getAbsolutePath(), Project.MSG_ERR);
            } else {
                createCount++;
            }
        }
    }
    return createCount;
}

private void logCreatedDirectories(int createCount) {
    log("Copied " + dirCopyMap.size()
            + " empty director"
            + (dirCopyMap.size() == 1 ? "y" : "ies")
            + " to " + createCount
            + " empty director"
            + (createCount == 1 ? "y" : "ies") + " under "
            + destDir.getAbsolutePath());
}