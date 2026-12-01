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
        SubBuildResult result = executeSubBuild(filenames[i]);
        if (result.thrownException != null) {
            buildException = handleSubBuildException(result, buildException);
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

private SubBuildResult executeSubBuild(String filename) {
    SubBuildResult result = new SubBuildResult();
    File file = null;
    String subdirPath = null;
    
    try {
        file = new File(filename);
        if (file.isDirectory()) {
            if (verbose) {
                subdirPath = file.getPath();
                log("Entering directory: " + subdirPath + "\n", Project.MSG_INFO);
            }
            if (genericantfile != null) {
                result.directory = file;
                file = genericantfile;
            } else {
                file = new File(file, antfile);
            }
        }
        execute(file, result.directory);
        if (verbose && subdirPath != null) {
            log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
        }
    } catch (Throwable ex) {
        if (!shouldContinueOnFailure(ex)) {
            if (verbose && subdirPath != null) {
                log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
            }
            throw convertToBuildException(ex);
        }
        result.thrownException = ex;
        result.file = file;
        result.subdirPath = subdirPath;
    }
    
    return result;
}

private boolean shouldContinueOnFailure(Throwable ex) {
    return getProject().isKeepGoingMode() || 
           (ex instanceof RuntimeException && !(ex instanceof BuildException));
}

private BuildException convertToBuildException(Throwable ex) {
    if (ex instanceof RuntimeException) {
        return (RuntimeException) ex;
    }
    return new BuildException(ex);
}

private BuildException handleSubBuildException(SubBuildResult result, BuildException buildException) {
    Throwable thrownException = result.thrownException;
    File file = result.file;
    String subdirPath = result.subdirPath;
    
    if (thrownException instanceof BuildException) {
        log("File '" + file
            + "' failed with message '"
            + thrownException.getMessage() + "'.", Project.MSG_ERR);
        if (buildException == null) {
            buildException = (BuildException) thrownException;
        }
    } else {
        log("Target '" + file
            + "' failed with message '"
            + thrownException.getMessage() + "'.", Project.MSG_ERR);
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

private static class SubBuildResult {
    File file;
    File directory;
    String subdirPath;
    Throwable thrownException;
}