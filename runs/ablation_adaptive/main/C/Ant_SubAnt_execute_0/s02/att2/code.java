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
            subdirPath = logEnteringDirectory(file);
            file = getAntFile(file);
        }
        execute(file, directory);
        logLeavingDirectory(subdirPath);
    } catch (RuntimeException | Error ex) {
        thrownException = handleBuildException(subdirPath, ex);
    }

    if (thrownException != null) {
        buildException = logAndCreateBuildException(file, buildException, thrownException);
        logLeavingDirectory(subdirPath);
    }
    return buildException;
}

private String logEnteringDirectory(File file) {
    String subdirPath = null;
    if (verbose) {
        subdirPath = file.getPath();
        log("Entering directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
    return subdirPath;
}

private File getAntFile(File file) {
    File directory;
    if (genericantfile != null) {
        directory = file;
        file = genericantfile;
    } else {
        file = new File(file, antfile);
    }
    return file;
}

private void logLeavingDirectory(String subdirPath) {
    if (verbose && subdirPath != null) {
        log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
}

private Throwable handleBuildException(String subdirPath, Throwable ex) {
    if (!(getProject().isKeepGoingMode())) {
        logLeavingDirectory(subdirPath);
        throw ex instanceof RuntimeException ? (RuntimeException) ex : new BuildException(ex);
    }
    return ex;
}

private BuildException logAndCreateBuildException(File file, BuildException buildException, Throwable thrownException) {
    log("File '" + file
            + "' failed with message '"
            + thrownException.getMessage() + "'.", Project.MSG_ERR);
    if (buildException == null) {
        buildException = thrownException instanceof BuildException ?
                (BuildException) thrownException : new BuildException(thrownException);
    }
    return buildException;
}