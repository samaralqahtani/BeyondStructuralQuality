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
        if (!(getProject().isKeepGoingMode())) {
            if (verbose && subdirPath != null) {
                log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
            }
            if (ex instanceof RuntimeException) {
                throw (RuntimeException) ex;
            } else {
                throw new BuildException(ex);
            }
        }
        result.thrownException = ex;
    }
    
    result.file = file;
    result.subdirPath = subdirPath;
    return result;
}

private BuildException handleBuildException(BuildResult result, BuildException buildException) {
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

private static class BuildResult {
    File file;
    String subdirPath;
    Throwable thrownException;
}