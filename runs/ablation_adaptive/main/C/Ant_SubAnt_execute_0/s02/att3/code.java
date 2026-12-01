public void execute() {
    validateBuildPath();
    String[] filenames = buildpath.list();
    if (filenames.length < 1) {
        log("No sub-builds to iterate on", Project.MSG_WARN);
        return;
    }
    BuildException buildException = null;
    for (String filename : filenames) {
        buildException = processFile(new File(filename), buildException);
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

private BuildException processFile(File file, BuildException buildException) {
    String subdirPath = null;
    try {
        subdirPath = enterDirectory(file);
        execute(file, file.isDirectory() ? file : null);
    } catch (RuntimeException | Error ex) {
        buildException = handleException(subdirPath, file, buildException, ex);
    } finally {
        leaveDirectory(subdirPath);
    }
    return buildException;
}

private String enterDirectory(File file) {
    String subdirPath = null;
    if (file.isDirectory()) {
        subdirPath = file.getPath();
        if (verbose) {
            log("Entering directory: " + subdirPath + "\n", Project.MSG_INFO);
        }
        if (genericantfile != null) {
            file = genericantfile;
        } else {
            file = new File(file, antfile);
        }
    }
    return subdirPath;
}

private void leaveDirectory(String subdirPath) {
    if (verbose && subdirPath != null) {
        log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
}

private BuildException handleException(String subdirPath, File file, BuildException buildException, Throwable ex) {
    if (!getProject().isKeepGoingMode()) {
        throw ex instanceof RuntimeException ? (RuntimeException) ex : new BuildException(ex);
    }
    log("File '" + file + "' failed with message '" + ex.getMessage() + "'.", Project.MSG_ERR);
    if (ex instanceof Error) {
        ex.printStackTrace(System.err);
    }
    if (buildException == null) {
        buildException = new BuildException(ex);
    }
    return buildException;
}