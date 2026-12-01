public void execute() {
    validateBuildPath();
    String[] filenames = buildpath.list();
    if (filenames.length < 1) {
        log("No sub-builds to iterate on", Project.MSG_WARN);
        return;
    }
    BuildException buildException = null;
    for (String filename : filenames) {
        buildException = processFile(filename, buildException);
    }
    if (buildException != null) {
        throw buildException;
    }
}

private void validateBuildPath() {
    if (buildpath == null) {
        throw new BuildException("No buildpath specified");
    }
}

private BuildException processFile(String filename, BuildException buildException) {
    File file = new File(filename);
    String subdirPath = null;
    Throwable thrownException = null;
    try {
        File directory = processDirectory(file);
        execute(file, directory);
    } catch (RuntimeException | Throwable ex) {
        thrownException = handleException(ex, subdirPath);
    }
    return logException(file, subdirPath, thrownException, buildException);
}

private File processDirectory(File file) {
    File directory = null;
    if (file.isDirectory()) {
        logDirectoryEntry(file);
        directory = file;
        file = (genericantfile != null) ? genericantfile : new File(file, antfile);
    }
    return directory;
}

private void logDirectoryEntry(File file) {
    if (verbose) {
        String subdirPath = file.getPath();
        log("Entering directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
}

private Throwable handleException(Throwable ex, String subdirPath) {
    if (!getProject().isKeepGoingMode()) {
        logDirectoryExit(subdirPath);
        throw (ex instanceof RuntimeException) ? (RuntimeException) ex : new BuildException(ex);
    }
    return ex;
}

private void logDirectoryExit(String subdirPath) {
    if (verbose && subdirPath != null) {
        log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
}

private BuildException logException(File file, String subdirPath, Throwable thrownException, BuildException buildException) {
    if (thrownException != null) {
        buildException = logBuildException(file, thrownException, buildException);
        logDirectoryExit(subdirPath);
    }
    return buildException;
}

private BuildException logBuildException(File file, Throwable thrownException, BuildException buildException) {
    String logMessage = (thrownException instanceof BuildException) ? "File '" : "Target '";
    log(logMessage + file + "' failed with message '" + thrownException.getMessage() + "'.", Project.MSG_ERR);
    if (!(thrownException instanceof BuildException)) {
        thrownException.printStackTrace(System.err);
    }
    return (buildException == null) ? new BuildException(thrownException) : buildException;
}