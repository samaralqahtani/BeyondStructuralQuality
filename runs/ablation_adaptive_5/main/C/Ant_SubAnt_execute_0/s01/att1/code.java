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
    File buildFile = null;
    File directory = null;
    String subdirPath = null;

    try {
        buildFile = new File(filename);

        if (buildFile.isDirectory()) {
            subdirPath = enterDirectory(buildFile);

            if (genericantfile != null) {
                directory = buildFile;
                buildFile = genericantfile;
            } else {
                buildFile = new File(buildFile, antfile);
            }
        }

        execute(buildFile, directory);
        return null;
    } catch (Throwable failure) {
        return handleSubBuildFailure(buildFile, failure);
    } finally {
        leaveDirectory(subdirPath);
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

private void leaveDirectory(String path) {
    if (verbose && path != null) {
        log("Leaving directory: " + path + "\n", Project.MSG_INFO);
    }
}

private BuildException handleSubBuildFailure(File buildFile,
                                             Throwable failure) {
    if (!getProject().isKeepGoingMode()) {
        if (failure instanceof RuntimeException) {
            throw (RuntimeException) failure;
        }
        throw new BuildException(failure);
    }

    if (failure instanceof BuildException) {
        log("File '" + buildFile + "' failed with message '"
            + failure.getMessage() + "'.", Project.MSG_ERR);
        return (BuildException) failure;
    }

    log("Target '" + buildFile + "' failed with message '"
        + failure.getMessage() + "'.", Project.MSG_ERR);
    failure.printStackTrace(System.err);
    return new BuildException(failure);
}