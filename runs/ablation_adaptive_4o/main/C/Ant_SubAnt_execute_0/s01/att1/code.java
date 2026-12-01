public void execute() {
    validateBuildPath();

    String[] filenames = buildpath.list();
    if (filenames.length < 1) {
        log("No sub-builds to iterate on", Project.MSG_WARN);
        return;
    }

    BuildException buildException = null;

    for (String filename : filenames) {
        File file = new File(filename);
        String subdirPath = null;

        try {
            subdirPath = handleDirectory(file);
            executeBuild(file);
        } catch (Throwable thrownException) {
            buildException = handleBuildException(file, subdirPath, thrownException, buildException);
        } finally {
            logLeavingDirectory(subdirPath);
        }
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

private String handleDirectory(File file) {
    if (!file.isDirectory()) {
        return null;
    }

    String subdirPath = file.getPath();
    if (verbose) {
        log("Entering directory: " + subdirPath + "\n", Project.MSG_INFO);
    }

    if (genericantfile != null) {
        file = genericantfile;
    } else {
        file = new File(file, antfile);
    }

    return subdirPath;
}

private void executeBuild(File file) throws BuildException {
    execute(file, file.isDirectory() ? file.getParentFile() : null);
}

private BuildException handleBuildException(File file, String subdirPath, Throwable thrownException, BuildException buildException) {
    if (!getProject().isKeepGoingMode()) {
        throw wrapThrowable(thrownException);
    }

    logBuildFailure(file, thrownException);

    if (buildException == null) {
        buildException = thrownException instanceof BuildException
                ? (BuildException) thrownException
                : new BuildException(thrownException);
    }

    return buildException;
}

private void logBuildFailure(File file, Throwable thrownException) {
    String message = "File '" + file + "' failed with message '" + thrownException.getMessage() + "'.";
    log(message, Project.MSG_ERR);

    if (!(thrownException instanceof BuildException)) {
        thrownException.printStackTrace(System.err);
    }
}

private void logLeavingDirectory(String subdirPath) {
    if (verbose && subdirPath != null) {
        log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
}

private BuildException wrapThrowable(Throwable thrownException) {
    if (thrownException instanceof BuildException) {
        return (BuildException) thrownException;
    }
    return new BuildException(thrownException);
}