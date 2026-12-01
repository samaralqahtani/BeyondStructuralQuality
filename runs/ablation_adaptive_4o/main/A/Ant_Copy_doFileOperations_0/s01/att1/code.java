protected void doFileOperations() {
    copyFiles();
    copyEmptyDirectories();
}

private void copyFiles() {
    if (fileCopyMap.isEmpty()) {
        return;
    }

    log("Copying " + fileCopyMap.size() + " file" + (fileCopyMap.size() == 1 ? "" : "s") + " to " + destDir.getAbsolutePath());

    Enumeration<String> fileKeys = fileCopyMap.keys();
    while (fileKeys.hasMoreElements()) {
        String fromFile = fileKeys.nextElement();
        String[] toFiles = fileCopyMap.get(fromFile);

        for (String toFile : toFiles) {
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
        fileUtils.copyFile(
            new File(fromFile), 
            new File(toFile), 
            executionFilters, 
            filterChains, 
            forceOverwrite, 
            preserveLastModified, 
            false, // append
            inputEncoding, 
            outputEncoding, 
            getProject(), 
            getForce()
        );
    } catch (IOException ioe) {
        handleCopyError(fromFile, toFile, ioe);
    }
}

private FilterSetCollection createExecutionFilters() {
    FilterSetCollection executionFilters = new FilterSetCollection();
    if (filtering) {
        executionFilters.addFilterSet(getProject().getGlobalFilterSet());
    }
    Enumeration<FilterSet> filterEnum = filterSets.elements();
    while (filterEnum.hasMoreElements()) {
        executionFilters.addFilterSet(filterEnum.nextElement());
    }
    return executionFilters;
}

private void handleCopyError(String fromFile, String toFile, IOException ioe) {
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
    if (!includeEmpty || dirCopyMap.isEmpty()) {
        return;
    }

    Enumeration<String[]> dirElements = dirCopyMap.elements();
    int createCount = 0;

    while (dirElements.hasMoreElements()) {
        String[] dirs = dirElements.nextElement();
        for (String dir : dirs) {
            File directory = new File(dir);
            if (!directory.exists() && directory.mkdirs()) {
                createCount++;
            } else if (!directory.exists()) {
                log("Unable to create directory " + directory.getAbsolutePath(), Project.MSG_ERR);
            }
        }
    }

    if (createCount > 0) {
        log("Copied " + dirCopyMap.size() + " empty director" + (dirCopyMap.size() == 1 ? "y" : "ies") +
            " to " + createCount + " empty director" + (createCount == 1 ? "y" : "ies") +
            " under " + destDir.getAbsolutePath());
    }
}