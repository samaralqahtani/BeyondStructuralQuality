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
        buildException = processSubBuild(filenames[i], buildException);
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

private BuildException processSubBuild(String filename, BuildException buildException) {
    File file = null;
    String subdirPath = null;
    Throwable thrownException = null;
    try {
        File directory = null;
        file = new File(filename);
        if (file.isDirectory()) {
            subdirPath = processDirectory(file);
            if (genericantfile != null) {
                directory = file;
                file = genericantfile;
            } else {
                file = new File(file, antfile);
            }
        }
        execute(file, directory);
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
    if (verbose) {
        subdirPath = file.getPath();
        log("Entering directory: " + subdirPath + "\n", Project.MSG_INFO);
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