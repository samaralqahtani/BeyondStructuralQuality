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
        if (result.thrownException != null) {
            buildException = handleBuildException(result, buildException);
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
    result.subdirPath = null;
    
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
        logDirectoryExit(result.subdirPath, false);
        
    } catch (Throwable ex) {
        result.thrownException = ex;
        logDirectoryExit(result.subdirPath, true);
    }
    
    return result;
}

private void logDirectoryExit(String subdirPath, boolean isError) {
    if (verbose && subdirPath != null) {
        log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
}

private BuildException handleBuildException(BuildResult result, BuildException buildException) {
    if (!getProject().isKeepGoingMode()) {
        if (result.thrownException instanceof RuntimeException) {
            throw (RuntimeException) result.thrownException;
        } else {
            throw new BuildException(result.thrownException);
        }
    }

    logBuildFailure(result);
    
    if (buildException == null) {
        if (result.thrownException instanceof BuildException) {
            return (BuildException) result.thrownException;
        } else {
            return new BuildException(result.thrownException);
        }
    }
    
    return buildException;
}

private void logBuildFailure(BuildResult result) {
    String messageType = (result.thrownException instanceof BuildException) ? "File" : "Target";
    log(messageType + " '" + result.file
        + "' failed with message '"
        + result.thrownException.getMessage() + "'.", Project.MSG_ERR);
    
    if (!(result.thrownException instanceof BuildException)) {
        result.thrownException.printStackTrace(System.err);
    }
}

private static class BuildResult {
    File file;
    String subdirPath;
    Throwable thrownException;
}