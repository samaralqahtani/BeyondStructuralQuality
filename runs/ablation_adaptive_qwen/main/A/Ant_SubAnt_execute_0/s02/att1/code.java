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
        BuildResult result = executeSubBuild(filenames[i]);
        if (result.exception != null) {
            buildException = handleBuildException(buildException, result);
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

private BuildResult executeSubBuild(String filename) {
    File file = new File(filename);
    String subdirPath = null;
    Throwable thrownException = null;
    
    try {
        File directory = null;
        if (file.isDirectory()) {
            if (verbose) {
                subdirPath = file.getPath();
                log("Entering directory: " + subdirPath + "\n", Project.MSG_INFO);
            }
            if (genericantfile != null) {
                directory = file;
                file = genericantfile;
            } else {
                file = new File(file, antfile);
            }
        }
        execute(file, directory);
    } catch (Throwable ex) {
        if (!shouldContinueOnFailure()) {
            logDirectoryExit(subdirPath);
            throw wrapException(ex);
        }
        thrownException = ex;
    }
    
    return new BuildResult(file, subdirPath, thrownException);
}

private boolean shouldContinueOnFailure() {
    return getProject().isKeepGoingMode();
}

private RuntimeException wrapException(Throwable ex) {
    return (ex instanceof RuntimeException) ? (RuntimeException) ex : new BuildException(ex);
}

private BuildException handleBuildException(BuildException buildException, BuildResult result) {
    logBuildFailure(result);
    
    if (buildException == null) {
        if (result.exception instanceof BuildException) {
            buildException = (BuildException) result.exception;
        } else {
            buildException = new BuildException(result.exception);
        }
    }
    
    logDirectoryExit(result.subdirPath);
    return buildException;
}

private void logBuildFailure(BuildResult result) {
    String messageType = (result.exception instanceof BuildException) ? "File" : "Target";
    log(messageType + " '" + result.file + "' failed with message '" 
        + result.exception.getMessage() + "'.", Project.MSG_ERR);
    
    if (!(result.exception instanceof BuildException)) {
        result.exception.printStackTrace(System.err);
    }
}

private void logDirectoryExit(String subdirPath) {
    if (verbose && subdirPath != null) {
        log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
}

private static class BuildResult {
    final File file;
    final String subdirPath;
    final Throwable exception;
    
    BuildResult(File file, String subdirPath, Throwable exception) {
        this.file = file;
        this.subdirPath = subdirPath;
        this.exception = exception;
    }
}