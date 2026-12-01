protected void checkConfiguration() throws BuildException {
    validateClassnameOrJar();
    validateForkMode();
    validateSpawnMode();
    logClasspathWarningIfNeeded();
    validateSpawnCompatibility();
    logAssertionsWarningIfNeeded();
    handleForkModeSettings();
    handleNonForkModeSettings();
    setupRedirector();
}

private void validateClassnameOrJar() throws BuildException {
    String classname = getCommandLine().getClassname();
    if (classname == null && getCommandLine().getJar() == null) {
        throw new BuildException("Classname must not be null.");
    }
}

private void validateForkMode() throws BuildException {
    if (!fork && getCommandLine().getJar() != null) {
        throw new BuildException("Cannot execute a jar in non-forked mode. Please set fork='true'.");
    }
}

private void validateSpawnMode() throws BuildException {
    if (spawn && !fork) {
        throw new BuildException("Cannot spawn a java process in non-forked mode. Please set fork='true'.");
    }
}

private void logClasspathWarningIfNeeded() {
    if (getCommandLine().getClasspath() != null && getCommandLine().getJar() != null) {
        log("When using 'jar' attribute classpath-settings are ignored. See the manual for more information.", Project.MSG_VERBOSE);
    }
}

private void validateSpawnCompatibility() throws BuildException {
    if (spawn && incompatibleWithSpawn) {
        logSpawnIncompatibilityWarnings();
        throw new BuildException("You have used an attribute or nested element which is not compatible with spawn");
    }
}

private void logSpawnIncompatibilityWarnings() {
    getProject().log("spawn does not allow attributes related to input, output, error, result", Project.MSG_ERR);
    getProject().log("spawn also does not allow timeout", Project.MSG_ERR);
    getProject().log("finally, spawn is not compatible with a nested I/O <redirector>", Project.MSG_ERR);
}

private void logAssertionsWarningIfNeeded() {
    if (getCommandLine().getAssertions() != null && !fork) {
        log("Assertion statements are currently ignored in non-forked mode");
    }
}

private void handleForkModeSettings() {
    if (fork) {
        handleForkSpecificSettings();
    }
}

private void handleForkSpecificSettings() {
    if (perm != null) {
        log("Permissions cannot be set this way in forked mode.", Project.MSG_WARN);
    }
    log(getCommandLine().describeCommand(), Project.MSG_VERBOSE);
}

private void handleNonForkModeSettings() {
    if (!fork) {
        logNonForkSpecificWarnings();
        setupDefaultPermissionsIfNeeded();
        log("Running in same VM " + getCommandLine().describeJavaCommand(), Project.MSG_VERBOSE);
    }
}

private void logNonForkSpecificWarnings() {
    if (getCommandLine().getVmCommand().size() > 1) {
        log("JVM args ignored when same JVM is used.", Project.MSG_WARN);
    }
    if (dir != null) {
        log("Working directory ignored when same JVM is used.", Project.MSG_WARN);
    }
    if (newEnvironment || envHasVariables()) {
        log("Changes to environment variables are ignored when same JVM is used.", Project.MSG_WARN);
    }
    if (getCommandLine().getBootclasspath() != null) {
        log("bootclasspath ignored when same JVM is used.", Project.MSG_WARN);
    }
}

private boolean envHasVariables() {
    return env != null && env.getVariables() != null;
}

private void setupDefaultPermissionsIfNeeded() {
    if (perm == null) {
        perm = new Permissions(true);
        log("Running " + getCommandLine().getClassname() + " with default permissions (exit forbidden)", Project.MSG_VERBOSE);
    }
}