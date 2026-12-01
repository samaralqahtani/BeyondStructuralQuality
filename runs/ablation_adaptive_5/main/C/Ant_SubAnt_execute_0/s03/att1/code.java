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

private void leaveDirectory(String path) {
    if (verbose && path != null) {
        log("Leaving directory: " + path + "\n", Project.MSG_INFO);
    }
}

private BuildException reportFailure(File file, Throwable failure) {
    if (failure instanceof BuildException) {
        log("File '" + file + "' failed with message '"
            + failure.getMessage() + "'.", Project.MSG_ERR);
        return (BuildException) failure;
    }

    log("Target '" + file + "' failed with message '"
        + failure.getMessage() + "'.", Project.MSG_ERR);
    failure.printStackTrace(System.err);
    return new BuildException(failure);
}