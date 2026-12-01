public void execute() {
    validateBuildPath();

    final String[] filenames = buildpath.list();
    if (filenames.length == 0) {
        log("No sub-builds to iterate on", Project.MSG_WARN);
        return;
    }

    BuildException firstFailure = null;
    for (String filename : filenames) {
        BuildException failure = executeSubBuild(filename);
        if (firstFailure == null && failure != null) {
            firstFailure = failure;
        }
    }

    if (firstFailure != null) {
        throw firstFailure;
    }
}

private void validateBuildPath() {
    if (buildpath == null) {
        throw new BuildException("No buildpath specified");
    }
}

private BuildException executeSubBuild(String filename) {
    File buildFile = null;
    String subdirectoryPath = null;

    try {
        buildFile = new File(filename);
        File directory = null;

        if (buildFile.isDirectory()) {
            subdirectoryPath = enterDirectory(buildFile);

            if (genericantfile != null) {
                directory = buildFile;
                buildFile = genericantfile;
            } else {
                buildFile = new File(buildFile, antfile);
            }
        }

        execute(buildFile, directory);
        return null;
    } catch (RuntimeException ex) {
        if (!getProject().isKeepGoingMode()) {
            throw ex;
        }
        return reportFailure(buildFile, ex);
    } catch (Throwable ex) {
        if (!getProject().isKeepGoingMode()) {
            throw new BuildException(ex);
        }
        return reportFailure(buildFile, ex);
    } finally {
        leaveDirectory(subdirectoryPath);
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

private BuildException reportFailure(File buildFile, Throwable failure) {
    if (failure instanceof BuildException) {
        log("File '" + buildFile
                + "' failed with message '"
                + failure.getMessage() + "'.",
            Project.MSG_ERR);
        return (BuildException) failure;
    }

    log("Target '" + buildFile
            + "' failed with message '"
            + failure.getMessage() + "'.",
        Project.MSG_ERR);
    failure.printStackTrace(System.err);
    return new BuildException(failure);
}