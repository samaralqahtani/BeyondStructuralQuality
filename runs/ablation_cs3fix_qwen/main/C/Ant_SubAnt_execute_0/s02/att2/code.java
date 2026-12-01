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
            handleBuildException(result, filenames[i]);
            
            if (buildException == null) {
                buildException = createBuildException(result.thrownException);
            }
            
            if (shouldExitOnFailure(result.thrownException)) {
                if (verbose && result.subdirPath != null) {
                    log("Leaving directory: " + result.subdirPath + "\n", Project.MSG_INFO);
                }
                throw buildException;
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
        File file = new File(filename);
        
        if (file.isDirectory()) {
            if (verbose) {
                result.subdirPath = file.getPath();
                log("Entering directory: " + result.subdirPath + "\n", Project.MSG_INFO);
            }
            
            if (genericantfile != null) {
                directory = file;
                file = genericantfile;
            } else {
                file = new File(file, antfile);
            }
        }
        
        execute(file, directory);
        
        if (verbose && result.subdirPath != null) {
            log("Leaving directory: " + result.subdirPath + "\n", Project.MSG_INFO);
        }
    } catch (Throwable ex) {
        result.thrownException = ex;
    }
    
    return result;
}

private void handleBuildException(BuildResult result, String filename) {
    File file = new File(filename);
    
    if (result.thrownException instanceof BuildException) {
        log("File '" + file
            + "' failed with message '"
            + result.thrownException.getMessage() + "'.", Project.MSG_ERR);
    } else {
        log("Target '" + file
            + "' failed with message '"
            + result.thrownException.getMessage() + "'.", Project.MSG_ERR);
        result.thrownException.printStackTrace(System.err);
    }
    
    if (verbose && result.subdirPath != null) {
        log("Leaving directory: " + result.subdirPath + "\n", Project.MSG_INFO);
    }
}

private BuildException createBuildException(Throwable thrownException) {
    if (thrownException instanceof BuildException) {
        return (BuildException) thrownException;
    } else {
        return new BuildException(thrownException);
    }
}

private boolean shouldExitOnFailure(Throwable thrownException) {
    return !(getProject().isKeepGoingMode());
}

private static class BuildResult {
    public Throwable thrownException = null;
    public String subdirPath = null;
}