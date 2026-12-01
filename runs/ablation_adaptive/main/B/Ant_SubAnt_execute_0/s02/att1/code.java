/**
public void execute() {
    validateBuildPath();

    final String[] filenames = buildpath.list();
    final int count = filenames.length;
    if (count < 1) {
        log("No sub-builds to iterate on", Project.MSG_WARN);
        return;
    }

    BuildException buildException = null;
    for (int i = 0; i < count; ++i) {
        buildException = processFile(filenames[i], buildException);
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
    File file = null;
    String subdirPath = null;
    Throwable thrownException = null;
    try {
        file = new File(filename);
        subdirPath = processDirectory(file);
        execute(file, file.isDirectory() ? file : null);
    } catch (RuntimeException | Error ex) {
        thrownException = handleBuildException(subdirPath, ex);
    }

    if (thrownException != null) {
        buildException = logBuildException(file, buildException, thrownException);
        logLeavingDirectory(subdirPath);
    }
    return buildException;
}

private String processDirectory(File file) {
    String subdirPath = null;
    if (file.isDirectory()) {
        subdirPath = file.getPath();
        logEnteringDirectory(subdirPath);
        if (genericantfile != null) {
            file = genericantfile;
        } else {
            file = new File(file, antfile);
        }
    }
    return subdirPath;
}

private void logEnteringDirectory(String subdirPath) {
    if (verbose && subdirPath != null) {
        log("Entering directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
}

private Throwable handleBuildException(String subdirPath, Throwable ex) {
    if (!getProject().isKeepGoingMode()) {
        logLeavingDirectory(subdirPath);
        if (ex instanceof RuntimeException) {
            throw (RuntimeException) ex;
        } else {
            throw new BuildException(ex);
        }
    }
    return ex;
}

private BuildException logBuildException(File file, BuildException buildException, Throwable thrownException) {
    log("Target '" + file + "' failed with message '" + thrownException.getMessage() + "'.", Project.MSG_ERR);
    if (thrownException instanceof Error) {
        thrownException.printStackTrace(System.err);
    }
    if (buildException == null) {
        buildException = new BuildException(thrownException);
    }
    return buildException;
}

private void logLeavingDirectory(String subdirPath) {
    if (verbose && subdirPath != null) {
        log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
}