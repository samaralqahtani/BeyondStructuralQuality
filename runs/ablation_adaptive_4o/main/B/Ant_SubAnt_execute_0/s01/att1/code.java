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
    File directory = file.isDirectory() ? file : null;
    execute(file, directory);
}

private BuildException handleBuildException(File file, String subdirPath, Throwable thrownException, BuildException currentException) {
    if (!getProject().isKeepGoingMode()) {
        throwException(thrownException, subdirPath);
    }

    logBuildFailure(file, thrownException);

    if (currentException == null) {
        return (thrownException instanceof BuildException)
                ? (BuildException) thrownException
                : new BuildException(thrownException);
    }

    return currentException;
}

private void throwException(Throwable thrownException, String subdirPath) {
    logLeavingDirectory(subdirPath);

    if (thrownException instanceof RuntimeException) {
        throw (RuntimeException) thrownException;
    } else {
        throw new BuildException(thrownException);
    }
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