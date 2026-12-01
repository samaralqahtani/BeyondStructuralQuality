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
        execute(file, file.isDirectory() ? file : null);
    } catch (RuntimeException | Error ex) {
        thrownException = handleBuildException(subdirPath, ex);
    }
    if (thrownException != null) {
        buildException = logBuildException(file, buildException, thrownException);
    }
    if (verbose && subdirPath != null) {
        log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
    return buildException;
}

private String processDirectory(File file) {
    String subdirPath = null;
    if (file.isDirectory()) {
        if (verbose) {
            subdirPath = file.getPath();
            log("Entering directory: " + subdirPath + "\n", Project.MSG_INFO);
        }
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
        if (verbose && subdirPath != null) {
            log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
        }
        throw ex instanceof RuntimeException ? (RuntimeException) ex : new BuildException(ex);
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