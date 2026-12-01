protected void checkConfiguration() throws BuildException {
    boolean jarExecution = getCommandLine().getJar() != null;

    validateRequiredConfiguration(jarExecution);
    validateExecutionMode(jarExecution);
    warnAboutIgnoredClasspath(jarExecution);
    validateSpawnConfiguration();
    warnAboutIgnoredAssertions();

    if (fork) {
        configureForkedExecution();
    } else {
        configureInProcessExecution();
    }

    setupRedirector();
}

private void validateRequiredConfiguration(boolean jarExecution)
        throws BuildException {
    if (getCommandLine().getClassname() == null && !jarExecution) {
        throw new BuildException("Classname must not be null.");
    }
}

private void validateExecutionMode(boolean jarExecution)
        throws BuildException {
    if (jarExecution && !fork) {
        throw new BuildException(
            "Cannot execute a jar in non-forked mode. Please set fork='true'. ");
    }

    if (spawn && !fork) {
        throw new BuildException(
            "Cannot spawn a java process in non-forked mode."
                + " Please set fork='true'. ");
    }
}

private void warnAboutIgnoredClasspath(boolean jarExecution) {
    if (jarExecution && getCommandLine().getClasspath() != null) {
        log("When using 'jar' attribute classpath-settings are ignored. "
                + "See the manual for more information.",
            Project.MSG_VERBOSE);
    }
}

private void validateSpawnConfiguration() throws BuildException {
    if (!spawn || !incompatibleWithSpawn) {
        return;
    }

    getProject().log(
        "spawn does not allow attributes related to input, output, error, result",
        Project.MSG_ERR);
    getProject().log(
        "spawn also does not allow timeout",
        Project.MSG_ERR);
    getProject().log(
        "finally, spawn is not compatible with a nested I/O <redirector>",
        Project.MSG_ERR);

    throw new BuildException(
        "You have used an attribute or nested element "
            + "which is not compatible with spawn");
}

private void warnAboutIgnoredAssertions() {
    if (getCommandLine().getAssertions() != null && !fork) {
        log("Assertion statements are currently ignored in non-forked mode");
    }
}

private void configureForkedExecution() {
    if (perm != null) {
        log("Permissions can not be set this way in forked mode.",
            Project.MSG_WARN);
    }

    log(getCommandLine().describeCommand(), Project.MSG_VERBOSE);
}

private void configureInProcessExecution() {
    warnAboutIgnoredInProcessSettings();
    configureDefaultPermissions();

    log("Running in same VM " + getCommandLine().describeJavaCommand(),
        Project.MSG_VERBOSE);
}

private void warnAboutIgnoredInProcessSettings() {
    if (getCommandLine().getVmCommand().size() > 1) {
        log("JVM args ignored when same JVM is used.", Project.MSG_WARN);
    }

    if (dir != null) {
        log("Working directory ignored when same JVM is used.",
            Project.MSG_WARN);
    }

    if (newEnvironment || env.getVariables() != null) {
        log("Changes to environment variables are ignored when same "
                + "JVM is used.",
            Project.MSG_WARN);
    }

    if (getCommandLine().getBootclasspath() != null) {
        log("bootclasspath ignored when same JVM is used.", Project.MSG_WARN);
    }
}

private void configureDefaultPermissions() {
    if (perm != null) {
        return;
    }

    perm = new Permissions(true);
    log("running " + getCommandLine().getClassname()
            + " with default permissions (exit forbidden)",
        Project.MSG_VERBOSE);
}