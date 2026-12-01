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
    File file = null;
    String subdirPath = null;

    try {
        File directory = null;
        file = new File(filename);

        if (file.isDirectory()) {
            subdirPath = enterDirectory(file);
            directory = getExecutionDirectory(file);
            file = getBuildFile(file);
        }

        execute(file, directory);
        return null;
    } catch (RuntimeException ex) {
        if (!getProject().isKeepGoingMode()) {
            throw ex;
        }
        return reportFailure(file, ex);
    } catch (Throwable ex) {
        if (!getProject().isKeepGoingMode()) {
            throw new BuildException(ex);
        }
        return reportFailure(file, ex);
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

private void leaveDirectory(String subdirPath) {
    if (verbose && subdirPath != null) {
        log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
}

private File getExecutionDirectory(File directory) {
    return genericantfile == null ? null : directory;
}

private File getBuildFile(File directory) {
    if (genericantfile != null) {
        return genericantfile;
    }
    return new File(directory, antfile);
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