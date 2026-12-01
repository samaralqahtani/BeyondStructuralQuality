/**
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
        buildException = processFile(filenames[i], buildException);
    }

    // check if one of the builds failed in keep going mode
    if (buildException != null) {
        throw buildException;
    }
}

private void validateBuildPath() {
    if (buildpath == null) {
        throw new BuildException("No buildpath specified");
    }
}

private BuildException processFile(String filename, BuildException buildException) {
    File file = null;
    String subdirPath = null;
    Throwable thrownException = null;
    try {
        File directory = null;
        file = new File(filename);
        if (file.isDirectory()) {
            subdirPath = handleDirectoryEntry(file);
            directory = handleGenericAntFile(file);
            file = handleAntFile(file);
        }
        execute(file, directory);
        logExitDirectory(subdirPath);
    } catch (RuntimeException | Throwable ex) {
        thrownException = handleException(subdirPath, ex);
    }
    return handleThrownException(file, buildException, thrownException);
}

private String handleDirectoryEntry(File file) {
    String subdirPath = null;
    if (verbose) {
        subdirPath = file.getPath();
        log("Entering directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
    return subdirPath;
}

private File handleGenericAntFile(File file) {
    File directory = null;
    if (genericantfile != null) {
        directory = file;
        file = genericantfile;
    }
    return directory;
}

private File handleAntFile(File file) {
    return new File(file, antfile);
}

private void logExitDirectory(String subdirPath) {
    if (verbose && subdirPath != null) {
        log("Leaving directory: " + subdirPath + "\n", Project.MSG_INFO);
    }
}

private Throwable handleException(String subdirPath, Throwable ex) {
    if (!(getProject().isKeepGoingMode())) {
        logExitDirectory(subdirPath);
        throw (ex instanceof RuntimeException) ? (RuntimeException) ex : new BuildException(ex);
    }
    return ex;
}

private BuildException handleThrownException(File file, BuildException buildException, Throwable thrownException) {
    if (thrownException != null) {
        logException(file, thrownException);
        if (buildException == null) {
            buildException = new BuildException(thrownException);
        }
    }
    return buildException;
}

private void logException(File file, Throwable thrownException) {
    log("File '" + file
            + "' failed with message '"
            + thrownException.getMessage() + "'.", Project.MSG_ERR);
    if (!(thrownException instanceof BuildException)) {
        thrownException.printStackTrace(System.err);
    }
}