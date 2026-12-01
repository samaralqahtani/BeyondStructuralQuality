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

    // check if one of the builds failed in keep going mode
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
        File directory = null;
        file = new File(filename);
        if (file.isDirectory()) {
            subdirPath = handleDirectory(file);
            directory = file;
            file = getAntFile(file);
        }
        execute(file, directory);
        logLeavingDirectory(subdirPath);
    } catch (RuntimeException | Error ex) {
        thrownException = handleBuildException(subdirPath, ex);
    }
    return handleThrownException(file, buildException, subdirPath, thrownException);
}

private String handleDirectory(File file) {
    String subdirPath = null;
    if (verbose) {
        subdirPath = file.getPath();
        log("Entering directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
    return subdirPath;
}

private File getAntFile(File file) {
    if (genericantfile != null) {
        return genericantfile;
    } else {
        return new File(file, antfile);
    }
}

private void logLeavingDirectory(String subdirPath) {
    if (verbose && subdirPath != null) {
        log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
}

private Throwable handleBuildException(String subdirPath, Throwable ex) {
    if (!(getProject().isKeepGoingMode())) {
        logLeavingDirectory(subdirPath);
        if (ex instanceof RuntimeException) {
            throw (RuntimeException) ex;
        } else {
            throw (Error) ex;
        }
    }
    return ex;
}

private BuildException handleThrownException(File file, BuildException buildException, String subdirPath, Throwable thrownException) {
    if (thrownException != null) {
        logError(file, thrownException);
        buildException = updateBuildException(buildException, thrownException);
        logLeavingDirectory(subdirPath);
    }
    return buildException;
}

private void logError(File file, Throwable thrownException) {
    log("Target '" + file
            + "' failed with message '"
            + thrownException.getMessage() + "'.", Project.MSG_ERR);
    if (!(thrownException instanceof BuildException)) {
        thrownException.printStackTrace(System.err);
    }
}

private BuildException updateBuildException(BuildException buildException, Throwable thrownException) {
    if (buildException == null) {
        if (thrownException instanceof BuildException) {
            return (BuildException) thrownException;
        } else {
            return new BuildException(thrownException);
        }
    }
    return buildException;
}