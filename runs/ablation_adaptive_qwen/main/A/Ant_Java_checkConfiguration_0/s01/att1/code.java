protected void checkConfiguration() throws BuildException {
    validateClassnameAndJar();
    validateForkRequirements();
    validateSpawnCompatibility();
    handleClasspathWithJar();
    handleAssertionsInNonForkedMode();
    handleForkSpecificValidations();
    handleNonForkSpecificValidations();
    setupRedirector();
}

private void validateClassnameAndJar() {
    String classname = getCommandLine().getClassname();
    if (classname == null && getCommandLine().getJar() == null) {
        throw new BuildException("Classname must not be null.");
    }
}

private void validateForkRequirements() {
    if (!fork && getCommandLine().getJar() != null) {
        throw new BuildException("Cannot execute a jar in non-forked mode."
                                 + " Please set fork='true'. ");
    }
    
    if (spawn && !fork) {
        throw new BuildException("Cannot spawn a java process in non-forked mode."
                                 + " Please set fork='true'. ");
    }
}

private void validateSpawnCompatibility() {
    if (spawn && incompatibleWithSpawn) {
        getProject().log("spawn does not allow attributes related to input, "
        + "output, error, result", Project.MSG_ERR);
        getProject().log("spawn also does not allow timeout", Project.MSG_ERR);
        getProject().log("finally, spawn is not compatible "
            + "with a nested I/O <redirector>", Project.MSG_ERR);
        throw new BuildException("You have used an attribute "
            + "or nested element which is not compatible with spawn");
    }
}

private void handleClasspathWithJar() {
    if (getCommandLine().getClasspath() != null
        && getCommandLine().getJar() != null) {
        log("When using 'jar' attribute classpath-settings are ignored. "
            + "See the manual for more information.", Project.MSG_VERBOSE);
    }
}

private void handleAssertionsInNonForkedMode() {
    if (getCommandLine().getAssertions() != null && !fork) {
        log("Assertion statements are currently ignored in non-forked mode");
    }
}

private void handleForkSpecificValidations() {
    if (fork) {
        if (perm != null) {
            log("Permissions can not be set this way in forked mode.", Project.MSG_WARN);
        }
        log(getCommandLine().describeCommand(), Project.MSG_VERBOSE);
    }
}

private void handleNonForkSpecificValidations() {
    if (!fork) {
        validateJvmArgsIgnored();
        validateWorkingDirectoryIgnored();
        validateEnvironmentIgnored();
        validateBootClasspathIgnored();
        setupDefaultPermissions();
        logRunningInSameVM();
    }
}

private void validateJvmArgsIgnored() {
    if (getCommandLine().getVmCommand().size() > 1) {
        log("JVM args ignored when same JVM is used.", Project.MSG_WARN);
    }
}

private void validateWorkingDirectoryIgnored() {
    if (dir != null) {
        log("Working directory ignored when same JVM is used.", Project.MSG_WARN);
    }
}

private void validateEnvironmentIgnored() {
    if (newEnvironment || null != env.getVariables()) {
        log("Changes to environment variables are ignored when same "
            + "JVM is used.", Project.MSG_WARN);
    }
}

private void validateBootClasspathIgnored() {
    if (getCommandLine().getBootclasspath() != null) {
        log("bootclasspath ignored when same JVM is used.", Project.MSG_WARN);
    }
}

private void setupDefaultPermissions() {
    if (perm == null) {
        perm = new Permissions(true);
        log("running " + this.getCommandLine().getClassname()
            + " with default permissions (exit forbidden)", Project.MSG_VERBOSE);
    }
}

private void logRunningInSameVM() {
    log("Running in same VM " + getCommandLine().describeJavaCommand(),
        Project.MSG_VERBOSE);
}