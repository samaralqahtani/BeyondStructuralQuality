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
        subdirPath = processDirectory(file);
        execute(file, directory);
        logDirectoryExit(subdirPath);
    } catch (RuntimeException | Throwable ex) {
        thrownException = handleException(subdirPath, ex);
    }
    return logAndReturnException(file, buildException, thrownException);
}

private String processDirectory(File file) {
    String subdirPath = null;
    if (file.isDirectory()) {
        subdirPath = logDirectoryEntry(file);
        file = updateFile(file);
    }
    return subdirPath;
}

private String logDirectoryEntry(File file) {
    String subdirPath = file.getPath();
    if (verbose) {
        log("Entering directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
    return subdirPath;
}

private File updateFile(File file) {
    if (genericantfile != null) {
        directory = file;
        file = genericantfile;
    } else {
        file = new File(file, antfile);
    }
    return file;
}

private void logDirectoryExit(String subdirPath) {
    if (verbose && subdirPath != null) {
        log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
}

private Throwable handleException(String subdirPath, Throwable ex) {
    if (!getProject().isKeepGoingMode()) {
        logDirectoryExit(subdirPath);
        throw ex instanceof RuntimeException ? (RuntimeException) ex : new BuildException(ex);
    }
    return ex;
}

private BuildException logAndReturnException(File file, BuildException buildException, Throwable thrownException) {
    if (thrownException != null) {
        buildException = logException(file, buildException, thrownException);
        logDirectoryExit(subdirPath);
    }
    return buildException;
}

private BuildException logException(File file, BuildException buildException, Throwable thrownException) {
    String message = thrownException instanceof BuildException ? "File '" : "Target '";
    log(message + file + "' failed with message '" + thrownException.getMessage() + "'.", Project.MSG_ERR);
    if (thrownException instanceof BuildException && buildException == null) {
        buildException = (BuildException) thrownException;
    } else {
        thrownException.printStackTrace(System.err);
        if (buildException == null) {
            buildException = new BuildException(thrownException);
        }
    }
    return buildException;
}