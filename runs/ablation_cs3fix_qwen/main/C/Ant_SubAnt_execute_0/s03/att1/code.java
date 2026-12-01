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
        SubBuildContext context = new SubBuildContext(filenames[i]);
        try {
            processSubBuild(context);
        } catch (Throwable ex) {
            if (!shouldContinueOnFailure(ex)) {
                cleanupAfterFailure(context);
                throwException(ex);
            }
            buildException = handleBuildFailure(context, ex, buildException);
        } finally {
            if (context.subdirPath != null) {
                log("Leaving directory: " + context.subdirPath + "\n", Project.MSG_INFO);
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

private void processSubBuild(SubBuildContext context) throws BuildException {
    prepareBuildContext(context);
    if (context.subdirPath != null) {
        log("Entering directory: " + context.subdirPath + "\n", Project.MSG_INFO);
    }
    execute(context.buildFile, context.directory);
}

private void prepareBuildContext(SubBuildContext context) {
    File file = new File(context.filename);
    if (file.isDirectory()) {
        context.subdirPath = file.getPath();
        context.directory = file;
        context.buildFile = (genericantfile != null) ? genericantfile : new File(file, antfile);
    } else {
        context.buildFile = file;
    }
}

private boolean shouldContinueOnFailure(Throwable ex) {
    return getProject().isKeepGoingMode() && !(ex instanceof RuntimeException && !getProject().isKeepGoingMode());
}

private void cleanupAfterFailure(SubBuildContext context) {
    if (context.subdirPath != null) {
        log("Leaving directory: " + context.subdirPath + "\n", Project.MSG_INFO);
    }
}

private void throwException(Throwable ex) {
    if (ex instanceof RuntimeException) {
        throw (RuntimeException) ex;
    } else {
        throw new BuildException(ex);
    }
}

private BuildException handleBuildFailure(SubBuildContext context, Throwable thrownException, BuildException buildException) {
    String errorMessage = (thrownException instanceof BuildException) 
        ? "File '" + context.buildFile + "' failed with message '" + thrownException.getMessage() + "'."
        : "Target '" + context.buildFile + "' failed with message '" + thrownException.getMessage() + "'.";
    
    log(errorMessage, Project.MSG_ERR);
    
    if (!(thrownException instanceof BuildException)) {
        thrownException.printStackTrace(System.err);
    }
    
    if (buildException == null) {
        return (thrownException instanceof BuildException) 
            ? (BuildException) thrownException 
            : new BuildException(thrownException);
    }
    return buildException;
}

private static class SubBuildContext {
    String filename;
    String subdirPath;
    File directory;
    File buildFile;
    
    SubBuildContext(String filename) {
        this.filename = filename;
    }
}