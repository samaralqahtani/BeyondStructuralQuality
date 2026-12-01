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
        File file = new File(filename);
        if (file.isDirectory()) {
            result = handleDirectoryBuild(file);
        } else {
            execute(file, null);
        }
    } catch (RuntimeException ex) {
        result.exception = processException(ex);
    } catch (Throwable ex) {
        result.exception = processException(ex);
    }
    
    return result;
}

private BuildResult handleDirectoryBuild(File directory) {
    BuildResult result = new BuildResult();
    result.file = directory;
    
    if (verbose) {
        result.subdirPath = directory.getPath();
        log("Entering directory: " + result.subdirPath + "\n", Project.MSG_INFO);
    }
    
    try {
        if (genericantfile != null) {
            execute(genericantfile, directory);
        } else {
            File buildFile = new File(directory, antfile);
            execute(buildFile, directory);
        }
    } finally {
        if (verbose && result.subdirPath != null) {
            log("Leaving directory: " + result.subdirPath + "\n", Project.MSG_INFO);
        }
    }
    
    return result;
}

private Throwable processException(Throwable ex) {
    if (!(getProject().isKeepGoingMode())) {
        throw ex instanceof RuntimeException ? (RuntimeException) ex : new BuildException(ex);
    }
    return ex;
}

private BuildException handleBuildException(BuildResult result, BuildException buildException) {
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
    return buildException;
}

private static class BuildResult {
    File file;
    String subdirPath;
    Throwable exception;
}