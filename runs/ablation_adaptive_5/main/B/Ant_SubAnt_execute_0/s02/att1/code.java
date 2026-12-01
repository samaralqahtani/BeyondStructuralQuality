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
        BuildException failure = executeBuild(filenames[i]);
        if (firstFailure == null && failure != null) {
            firstFailure = failure;
        }
    }

    if (firstFailure != null) {
        throw firstFailure;
    }
}

private BuildException executeBuild(String filename) {
    File file = null;
    String subdirPath = null;

    try {
        File directory = null;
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
    } catch (Throwable failure) {
        if (!getProject().isKeepGoingMode()) {
            leaveDirectory(subdirPath);
            rethrowFailure(failure);
        }

        BuildException buildFailure = reportFailure(file, failure);
        leaveDirectory(subdirPath);
        return buildFailure;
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

private void rethrowFailure(Throwable failure) {
    if (failure instanceof RuntimeException) {
        throw (RuntimeException) failure;
    }
    throw new BuildException(failure);
}

private BuildException reportFailure(File file, Throwable failure) {
    if (failure instanceof BuildException) {
        log("File '" + file
            + "' failed with message '"
            + failure.getMessage() + "'.", Project.MSG_ERR);
        return (BuildException) failure;
    }

    log("Target '" + file
        + "' failed with message '"
        + failure.getMessage() + "'.", Project.MSG_ERR);
    failure.printStackTrace(System.err);
    return new BuildException(failure);
}