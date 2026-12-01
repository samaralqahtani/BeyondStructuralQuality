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
        if (shouldStopOnException(ex)) {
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

private boolean shouldStopOnException(Throwable ex) {
    return !(getProject().isKeepGoingMode());
}

private RuntimeException wrapException(Throwable ex) {
    if (ex instanceof RuntimeException) {
        return (RuntimeException) ex;
    } else {
        return new BuildException(ex);
    }
}

private BuildException handleBuildException(BuildException buildException, BuildResult result) {
    if (result.exception instanceof BuildException) {
        log("File '" + result.file
            + "' failed with message '"
            + result.exception.getMessage() + "'.", Project.MSG_ERR);
        if (buildException == null) {
            buildException = (BuildException) result.exception;
        }
    } else {
        log("Target '" + result.file
            + "' failed with message '"
            + result.exception.getMessage() + "'.", Project.MSG_ERR);
        result.exception.printStackTrace(System.err);
        if (buildException == null) {
            buildException = new BuildException(result.exception);
        }
    }
    
    if (verbose && result.subdirPath != null) {
        log("Leaving directory: " + result.subdirPath + "\n", Project.MSG_INFO);
    }
    
    return buildException;
}

private static class BuildResult {
    Throwable exception;
    File file;
    String subdirPath;
}