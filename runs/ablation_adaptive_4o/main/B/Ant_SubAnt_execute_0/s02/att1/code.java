public void execute() {
    validateBuildPath();

    String[] filenames = buildpath.list();
    if (filenames.length < 1) {
        log("No sub-builds to iterate on", Project.MSG_WARN);
        return;
    }

    BuildException buildException = null;

    for (String filename : filenames) {
        buildException = processBuildFile(filename, buildException);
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

private BuildException processBuildFile(String filename, BuildException buildException) {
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
        thrownException = handleThrowable(file, subdirPath, ex);
    }

    return updateBuildException(file, thrownException, buildException);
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

private Throwable handleThrowable(File file, String subdirPath, Throwable ex) {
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

private BuildException updateBuildException(File file, Throwable thrownException, BuildException buildException) {
    if (thrownException == null) {
        return buildException;
    }

    logError(file, thrownException);

    if (buildException == null) {
        if (thrownException instanceof BuildException) {
            return (BuildException) thrownException;
        } else {
            return new BuildException(thrownException);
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