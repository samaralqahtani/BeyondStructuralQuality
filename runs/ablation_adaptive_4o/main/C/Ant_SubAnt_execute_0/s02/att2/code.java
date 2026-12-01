public void execute() {
    validateBuildPath();

    String[] filenames = buildpath.list();
    if (filenames.length < 1) {
        log("No sub-builds to iterate on", Project.MSG_WARN);
        return;
    }

    BuildException buildException = null;

    for (int i = 0; i < filenames.length; i++) {
        File file = new File(filenames[i]);
        String subdirPath = null;
        Throwable thrownException = null;

        try {
            subdirPath = handleDirectory(file);
            execute(file, file.isDirectory() ? getDirectory(file) : null);
            logLeavingDirectory(subdirPath);
        } catch (Throwable ex) {
            thrownException = handleThrowable(ex, subdirPath);
        }

        buildException = processThrownException(file, thrownException, buildException);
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
    if (file.isDirectory()) {
        String subdirPath = file.getPath();
        if (verbose) {
            log("Entering directory: " + subdirPath + "\n", Project.MSG_INFO);
        }
        return subdirPath;
    }
    return null;
}

private File getDirectory(File file) {
    return genericantfile != null ? genericantfile : new File(file, antfile);
}

private void logLeavingDirectory(String subdirPath) {
    if (verbose && subdirPath != null) {
        log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
}

private Throwable handleThrowable(Throwable ex, String subdirPath) {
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

private BuildException processThrownException(File file, Throwable thrownException, BuildException buildException) {
    if (thrownException != null) {
        logError(file, thrownException);
        if (buildException == null) {
            buildException = thrownException instanceof BuildException
                    ? (BuildException) thrownException
                    : new BuildException(thrownException);
        }
    }
    return buildException;
}

private void logError(File file, Throwable thrownException) {
    String message = "File '" + file + "' failed with message '" + thrownException.getMessage() + "'.";
    log(message, Project.MSG_ERR);
    if (!(thrownException instanceof BuildException)) {
        thrownException.printStackTrace(System.err);
    }
}