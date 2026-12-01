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
        buildException = processBuildFile(filenames[i], buildException);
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

private BuildException processBuildFile(String filename, BuildException buildException) {
    File file = null;
    String subdirPath = null;
    Throwable thrownException = null;
    
    try {
        File directory = null;
        file = new File(filename);
        
        if (file.isDirectory()) {
            subdirPath = processDirectory(file);
            directory = determineDirectory(file);
            file = determineBuildFile(file, directory);
        }
        
        execute(file, directory);
        logDirectoryExit(subdirPath);
        
    } catch (RuntimeException ex) {
        thrownException = ex;
        buildException = handleBuildException(file, thrownException, buildException, subdirPath);
    } catch (Throwable ex) {
        thrownException = ex;
        buildException = handleBuildException(file, thrownException, buildException, subdirPath);
    }
    
    return buildException;
}

private String processDirectory(File file) {
    if (verbose) {
        String path = file.getPath();
        log("Entering directory: " + path + "\n", Project.MSG_INFO);
        return path;
    }
    return null;
}

private File determineDirectory(File file) {
    return (genericantfile != null) ? file : null;
}

private File determineBuildFile(File file, File directory) {
    return (directory != null) ? genericantfile : new File(file, antfile);
}

private void logDirectoryExit(String subdirPath) {
    if (verbose && subdirPath != null) {
        log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
}

private BuildException handleBuildException(File file, Throwable thrownException, 
                                           BuildException buildException, String subdirPath) {
    if (!getProject().isKeepGoingMode()) {
        logDirectoryExit(subdirPath);
        if (thrownException instanceof RuntimeException) {
            throw (RuntimeException) thrownException;
        } else {
            throw new BuildException(thrownException);
        }
    }
    
    return logAndTrackException(file, thrownException, buildException, subdirPath);
}

private BuildException logAndTrackException(File file, Throwable thrownException, 
                                          BuildException buildException, String subdirPath) {
    String messageType = (thrownException instanceof BuildException) ? "File" : "Target";
    log(messageType + " '" + file + "' failed with message '" + 
        thrownException.getMessage() + "'.", Project.MSG_ERR);
    
    if (!(thrownException instanceof BuildException)) {
        thrownException.printStackTrace(System.err);
    }
    
    if (buildException == null) {
        buildException = (thrownException instanceof BuildException) ? 
                         (BuildException) thrownException : 
                         new BuildException(thrownException);
    }
    
    logDirectoryExit(subdirPath);
    return buildException;
}