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
    BuildResult result = new BuildResult();
    File file = null;
    String subdirPath = null;
    
    try {
        File directory = null;
        file = new File(filename);
        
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
        
        if (verbose && subdirPath != null) {
            log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
        }
        
    } catch (Throwable ex) {
        if (!shouldContinueOnFailure(ex)) {
            if (verbose && subdirPath != null) {
                log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
            }
            throw wrapException(ex);
        }
        result.exception = ex;
    }
    
    result.file = file;
    result.subdirPath = subdirPath;
    return result;
}

private boolean shouldContinueOnFailure(Throwable ex) {
    return getProject().isKeepGoingMode();
}

private RuntimeException wrapException(Throwable ex) {
    if (ex instanceof RuntimeException) {
        return (RuntimeException) ex;
    }
    return new BuildException(ex);
}

private BuildException handleBuildException(BuildException buildException, BuildResult result) {
    Throwable thrownException = result.exception;
    File file = result.file;
    String subdirPath = result.subdirPath;
    
    if (thrownException instanceof BuildException) {
        log("File '" + file + "' failed with message '" + thrownException.getMessage() + "'.", Project.MSG_ERR);
        if (buildException == null) {
            buildException = (BuildException) thrownException;
        }
    } else {
        log("Target '" + file + "' failed with message '" + thrownException.getMessage() + "'.", Project.MSG_ERR);
        thrownException.printStackTrace(System.err);
        if (buildException == null) {
            buildException = new BuildException(thrownException);
        }
    }
    
    if (verbose && subdirPath != null) {
        log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
    
    return buildException;
}

private static class BuildResult {
    Throwable exception;
    File file;
    String subdirPath;
}