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
        subdirPath = processDirectory(file);
        execute(file, file.isDirectory() ? file : null);
    } catch (RuntimeException | Error ex) {
        thrownException = handleBuildException(subdirPath, ex);
    }
    return thrownException != null ? logBuildException(file, thrownException, buildException) : buildException;
}

private String processDirectory(File file) {
    String subdirPath = null;
    if (file.isDirectory()) {
        subdirPath = file.getPath();
        logDirectoryChange(subdirPath, "Entering directory: ");
        if (genericantfile != null) {
            file = genericantfile;
        } else {
            file = new File(file, antfile);
        }
    }
    return subdirPath;
}

private Throwable handleBuildException(String subdirPath, Throwable ex) {
    if (!getProject().isKeepGoingMode()) {
        logDirectoryChange(subdirPath, "Leaving directory: ");
        throw ex instanceof RuntimeException ? (RuntimeException) ex : new BuildException(ex);
    }
    return ex;
}

private void logDirectoryChange(String subdirPath, String message) {
    if (verbose && subdirPath != null) {
        log(message + subdirPath + "\n", Project.MSG_INFO);
    }
}

private BuildException logBuildException(File file, Throwable thrownException, BuildException buildException) {
    log("File '" + file + "' failed with message '" + thrownException.getMessage() + "'.", Project.MSG_ERR);
    if (thrownException instanceof Error) {
        thrownException.printStackTrace(System.err);
    }
    if (buildException == null) {
        buildException = new BuildException(thrownException);
    }
    return buildException;
}