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
        File directory = null;

        if (file.isDirectory()) {
            subdirPath = handleDirectory(file);
            directory = file;
            file = resolveAntFile(file);
        }

        execute(file, directory);

        if (verbose && subdirPath != null) {
            log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
        }
    } catch (Throwable ex) {
        thrownException = handleException(file, subdirPath, ex);
    }

    return updateBuildException(file, thrownException, buildException, subdirPath);
}

private String handleDirectory(File file) {
    String subdirPath = file.getPath();
    if (verbose) {
        log("Entering directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
    return subdirPath;
}

private File resolveAntFile(File directory) {
    return (genericantfile != null) ? genericantfile : new File(directory, antfile);
}

private Throwable handleException(File file, String subdirPath, Throwable ex) {
    if (!getProject().isKeepGoingMode()) {
        if (verbose && subdirPath != null) {
            log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
        }
        if (ex instanceof RuntimeException) {
            throw (RuntimeException) ex;
        } else {
            throw new BuildException(ex);
        }
    }
    return ex;
}

private BuildException updateBuildException(File file, Throwable thrownException, BuildException buildException, String subdirPath) {
    if (thrownException != null) {
        logFailure(file, thrownException);

        if (buildException == null) {
            buildException = (thrownException instanceof BuildException)
                    ? (BuildException) thrownException
                    : new BuildException(thrownException);
        }

        if (verbose && subdirPath != null) {
            log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
        }
    }
    return buildException;
}

private void logFailure(File file, Throwable thrownException) {
    String message = "File '" + file + "' failed with message '" + thrownException.getMessage() + "'.";
    log(message, Project.MSG_ERR);

    if (!(thrownException instanceof BuildException)) {
        thrownException.printStackTrace(System.err);
    }
}