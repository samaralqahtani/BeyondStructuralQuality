public void execute() {
    if (buildpath == null) {
        throw new BuildException("No buildpath specified");
    }

    String[] filenames = buildpath.list();
    if (filenames.length == 0) {
        log("No sub-builds to iterate on", Project.MSG_WARN);
        return;
    }

    BuildException firstFailure = null;
    for (int i = 0; i < filenames.length; i++) {
        BuildException failure = executeSubBuild(filenames[i]);
        if (firstFailure == null && failure != null) {
            firstFailure = failure;
        }
    }

    if (firstFailure != null) {
        throw firstFailure;
    }
}

private BuildException executeSubBuild(String filename) {
    File file = null;
    File directory = null;
    String subdirPath = null;

    try {
        file = new File(filename);

        if (file.isDirectory()) {
            subdirPath = enterDirectory(file);

            if (genericantfile != null) {
                directory = file;
                file = genericantfile;
            } else {
                file = new File(file, antfile);
            }
        }

        execute(file, directory);
        leaveDirectory(subdirPath);
        return null;
    } catch (Throwable ex) {
        if (!getProject().isKeepGoingMode()) {
            leaveDirectory(subdirPath);
            rethrow(ex);
        }

        BuildException failure = reportFailure(file, ex);
        leaveDirectory(subdirPath);
        return failure;
    }
}

private String enterDirectory(File directory) {
    if (!verbose) {
        return null;
    }

    String path = directory.getPath();
    log("Entering directory: " + path + "\n", Project.MSG_INFO);
    return path;
}

private void leaveDirectory(String subdirPath) {
    if (verbose && subdirPath != null) {
        log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
}

private void rethrow(Throwable ex) {
    if (ex instanceof RuntimeException) {
        throw (RuntimeException) ex;
    }
    throw new BuildException(ex);
}

private BuildException reportFailure(File file, Throwable ex) {
    if (ex instanceof BuildException) {
        log("File '" + file
            + "' failed with message '"
            + ex.getMessage() + "'.", Project.MSG_ERR);
        return (BuildException) ex;
    }

    log("Target '" + file
        + "' failed with message '"
        + ex.getMessage() + "'.", Project.MSG_ERR);
    ex.printStackTrace(System.err);
    return new BuildException(ex);
}