public void execute() {
    if (buildpath == null) {
        throw new BuildException("No buildpath specified");
    }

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
            buildException = handleBuildException(result, buildException);
        }
    }
    
    if (buildException != null) {
        throw buildException;
    }
}

private BuildResult executeSubBuild(String filename) {
    BuildResult result = new BuildResult();
    File directory = null;
    String subdirPath = null;
    
    try {
        File file = new File(filename);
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
        result.file = file;
        result.subdirPath = subdirPath;
        execute(file, directory);
    } catch (Throwable ex) {
        result.exception = ex;
        result.subdirPath = subdirPath;
    }
    
    return result;
}

private BuildException handleBuildException(BuildResult result, BuildException buildException) {
    if (!(getProject().isKeepGoingMode())) {
        if (verbose && result.subdirPath != null) {
            log("Leaving directory: " + result.subdirPath + "\n", Project.MSG_INFO);
        }
        if (result.exception instanceof RuntimeException) {
            throw (RuntimeException) result.exception;
        } else {
            throw new BuildException(result.exception);
        }
    }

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
    File file;
    String subdirPath;
    Throwable exception;
}