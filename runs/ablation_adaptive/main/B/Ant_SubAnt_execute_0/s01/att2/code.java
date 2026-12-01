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
        buildException = executeBuild(filename, buildException);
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

private BuildException executeBuild(String filename, BuildException buildException) {
    File file = null;
    String subdirPath = null;
    Throwable thrownException = null;
    try {
        file = new File(filename);
        subdirPath = executeFile(file);
    } catch (RuntimeException | Error ex) {
        thrownException = handleBuildException(file, subdirPath, ex);
    }

    if (thrownException != null) {
        buildException = logBuildException(file, subdirPath, buildException, thrownException);
    }
    return buildException;
}

private String executeFile(File file) throws BuildException {
    String subdirPath = null;
    if (file.isDirectory()) {
        subdirPath = handleDirectory(file);
        file = getFile(file);
    }
    execute(file, file.isDirectory() ? file : null);
    if (verbose && subdirPath != null) {
        log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
    return subdirPath;
}

private String handleDirectory(File file) {
    String subdirPath = file.getPath();
    if (verbose) {
        log("Entering directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
    return subdirPath;
}

private File getFile(File file) {
    return genericantfile != null ? genericantfile : new File(file, antfile);
}

private Throwable handleBuildException(File file, String subdirPath, Throwable ex) {
    if (!getProject().isKeepGoingMode()) {
        if (verbose && subdirPath != null) {
            log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
        }
        throw ex instanceof RuntimeException ? (RuntimeException) ex : new BuildException(ex);
    }
    return ex;
}

private BuildException logBuildException(File file, String subdirPath, BuildException buildException, Throwable thrownException) {
    log("File '" + file + "' failed with message '" + thrownException.getMessage() + "'.", Project.MSG_ERR);
    if (thrownException instanceof Error) {
        thrownException.printStackTrace(System.err);
    }
    if (buildException == null) {
        buildException = new BuildException(thrownException);
    }
    if (verbose && subdirPath != null) {
        log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
    return buildException;
}