public void execute() {
    validateBuildpath();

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

private void validateBuildpath() {
    if (buildpath == null) {
        throw new BuildException("No buildpath specified");
    }
}

private BuildException executeSubBuild(String filename) {
    File buildFile = null;
    File directory = null;
    String subdirPath = null;
    Throwable failure = null;

    try {
        buildFile = new File(filename);

        if (buildFile.isDirectory()) {
            subdirPath = enterDirectory(buildFile);
            directory = buildFile;
            buildFile = getBuildFile(buildFile);
        }

        execute(buildFile, directory);
        leaveDirectory(subdirPath);
        return null;
    } catch (Throwable ex) {
        if (!getProject().isKeepGoingMode()) {
            leaveDirectory(subdirPath);
            rethrow(ex);
        }
        failure = ex;
    }

    BuildException result = reportFailure(buildFile, failure);
    leaveDirectory(subdirPath);
    return result;
}

private String enterDirectory(File directory) {
    if (!verbose) {
        return null;
    }

    String path = directory.getPath();
    log("Entering directory: " + path + "\n", Project.MSG_INFO);
    return path;
}

private void leaveDirectory(String path) {
    if (verbose && path != null) {
        log("Leaving directory: " + path + "\n", Project.MSG_INFO);
    }
}

private File getBuildFile(File directory) {
    if (genericantfile != null) {
        return genericantfile;
    }
    return new File(directory, antfile);
}

private void rethrow(Throwable ex) {
    if (ex instanceof RuntimeException) {
        throw (RuntimeException) ex;
    }
    throw new BuildException(ex);
}

private BuildException reportFailure(File buildFile, Throwable failure) {
    if (failure instanceof BuildException) {
        log("File '" + buildFile
            + "' failed with message '"
            + failure.getMessage() + "'.", Project.MSG_ERR);
        return (BuildException) failure;
    }

    log("Target '" + buildFile
        + "' failed with message '"
        + failure.getMessage() + "'.", Project.MSG_ERR);
    failure.printStackTrace(System.err);
    return new BuildException(failure);
}