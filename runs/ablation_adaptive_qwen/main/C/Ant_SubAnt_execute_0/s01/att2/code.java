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
            if (!getProject().isKeepGoingMode()) {
                handleDirectoryExit(result.subdirPath);
                if (result.exception instanceof BuildException) {
                    throw (BuildException) result.exception;
                } else {
                    throw new BuildException(result.exception);
                }
            }
            
            logBuildFailure(result.file, result.exception);
            handleDirectoryExit(result.subdirPath);
            
            if (buildException == null) {
                buildException = createBuildException(result.exception);
            }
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
    BuildResult result = new BuildResult();
    try {
        File directory = null;
        result.file = new File(filename);
        if (result.file.isDirectory()) {
            if (verbose) {
                result.subdirPath = result.file.getPath();
                log("Entering directory: " + result.subdirPath + "\n", Project.MSG_INFO);
            }
            if (genericantfile != null) {
                directory = result.file;
                result.file = genericantfile;
            } else {
                result.file = new File(result.file, antfile);
            }
        }
        execute(result.file, directory);
    } catch (Throwable ex) {
        result.exception = ex;
    }
    return result;
}

private void handleDirectoryExit(String subdirPath) {
    if (verbose && subdirPath != null) {
        log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
}

private void logBuildFailure(File file, Throwable exception) {
    String messageType = (exception instanceof BuildException) ? "File" : "Target";
    log(messageType + " '" + file
        + "' failed with message '"
        + exception.getMessage() + "'.", Project.MSG_ERR);
    
    if (!(exception instanceof BuildException)) {
        exception.printStackTrace(System.err);
    }
}

private BuildException createBuildException(Throwable exception) {
    if (exception instanceof BuildException) {
        return (BuildException) exception;
    } else {
        return new BuildException(exception);
    }
}

private static class BuildResult {
    File file = null;
    String subdirPath = null;
    Throwable exception = null;
}