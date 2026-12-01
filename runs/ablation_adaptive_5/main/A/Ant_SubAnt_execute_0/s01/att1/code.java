public void execute() {
    validateBuildpath();

    final String[] filenames = buildpath.list();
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

private void validateBuildpath() {
    if (buildpath == null) {
        throw new BuildException("No buildpath specified");
    }
}

private BuildException executeSubBuild(String filename) {
    File file = new File(filename);
    File directory = null;
    String subdirPath = null;

    try {
        if (file.isDirectory()) {
            subdirPath = file.getPath();
            logEnteringDirectory(subdirPath);

            if (genericantfile != null) {
                directory = file;
                file = genericantfile;
            } else {
                file = new File(file, antfile);
            }
        }

        execute(file, directory);
        return null;
    } catch (Throwable failure) {
        if (!getProject().isKeepGoingMode()) {
            rethrow(failure);
        }
        return reportFailure(file, failure);
    } finally {
        logLeavingDirectory(subdirPath);
    }
}

private void rethrow(Throwable failure) {
    if (failure instanceof RuntimeException) {
        throw (RuntimeException) failure;
    }
    throw new BuildException(failure);
}

private BuildException reportFailure(File file, Throwable failure) {
    if (failure instanceof BuildException) {
        log("File '" + file
                + "' failed with message '"
                + failure.getMessage() + "'.",
            Project.MSG_ERR);
        return (BuildException) failure;
    }

    log("Target '" + file
            + "' failed with message '"
            + failure.getMessage() + "'.",
        Project.MSG_ERR);
    failure.printStackTrace(System.err);
    return new BuildException(failure);
}

private void logEnteringDirectory(String subdirPath) {
    if (verbose) {
        log("Entering directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
}

private void logLeavingDirectory(String subdirPath) {
    if (verbose && subdirPath != null) {
        log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
}