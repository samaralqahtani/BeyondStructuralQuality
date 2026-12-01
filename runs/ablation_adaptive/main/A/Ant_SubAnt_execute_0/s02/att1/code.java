/**
public void execute() {
    validateBuildPath();
    final String[] filenames = buildpath.list();
    if (filenames.length < 1) {
        log("No sub-builds to iterate on", Project.MSG_WARN);
        return;
    }
    BuildException buildException = null;
    for (String filename : filenames) {
        buildException = processFile(buildException, filename);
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

private BuildException processFile(BuildException buildException, String filename) {
    File file = new File(filename);
    String subdirPath = null;
    Throwable thrownException = null;
    try {
        subdirPath = processDirectory(file);
        execute(file, directory);
        logDirectoryExit(subdirPath);
    } catch (RuntimeException | Throwable ex) {
        thrownException = handleException(subdirPath, ex);
    }
    return logException(buildException, file, subdirPath, thrownException);
}

private String processDirectory(File file) {
    String subdirPath = null;
    if (file.isDirectory()) {
        subdirPath = logDirectoryEntry(file);
        file = getAntFile(file);
    }
    return subdirPath;
}

private String logDirectoryEntry(File file) {
    String subdirPath = file.getPath();
    if (verbose) {
        log("Entering directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
    return subdirPath;
}

private File getAntFile(File file) {
    if (genericantfile != null) {
        directory = file;
        return genericantfile;
    } else {
        return new File(file, antfile);
    }
}

private void logDirectoryExit(String subdirPath) {
    if (verbose && subdirPath != null) {
        log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
}

private Throwable handleException(String subdirPath, Throwable ex) {
    if (!getProject().isKeepGoingMode()) {
        logDirectoryExit(subdirPath);
        throw (ex instanceof RuntimeException) ? (RuntimeException) ex : new BuildException(ex);
    }
    return ex;
}

private BuildException logException(BuildException buildException, File file, String subdirPath, Throwable thrownException) {
    if (thrownException != null) {
        buildException = logBuildException(buildException, file, thrownException);
        logDirectoryExit(subdirPath);
    }
    return buildException;
}

private BuildException logBuildException(BuildException buildException, File file, Throwable thrownException) {
    String logMessage = (thrownException instanceof BuildException) ? "File '" : "Target '";
    log(logMessage + file + "' failed with message '" + thrownException.getMessage() + "'.", Project.MSG_ERR);
    if (!(thrownException instanceof BuildException)) {
        thrownException.printStackTrace(System.err);
    }
    return (buildException == null) ? new BuildException(thrownException) : buildException;
}