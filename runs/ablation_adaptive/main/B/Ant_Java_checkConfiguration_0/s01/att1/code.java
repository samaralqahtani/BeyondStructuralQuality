protected void checkConfiguration() throws BuildException {
    CommandlineJava commandLine = getCommandLine();
    String classname = commandLine.getClassname();

    validateClassname(classname);
    validateJar(commandLine);
    validateSpawn();
    validateClasspath(commandLine);
    validateAssertions(commandLine);
    validateFork(commandLine);

    setupRedirector();
}

private void validateClassname(String classname) throws BuildException {
    if (classname == null && getCommandLine().getJar() == null) {
        throw new BuildException("Classname must not be null.");
    }
}

private void validateJar(CommandlineJava commandLine) throws BuildException {
    if (!fork && commandLine.getJar() != null) {
        throw new BuildException("Cannot execute a jar in non-forked mode. Please set fork='true'. ");
    }
}

private void validateSpawn() throws BuildException {
    if (spawn && !fork) {
        throw new BuildException("Cannot spawn a java process in non-forked mode. Please set fork='true'. ");
    }
}

private void validateClasspath(CommandlineJava commandLine) {
    if (commandLine.getClasspath() != null && commandLine.getJar() != null) {
        log("When using 'jar' attribute classpath-settings are ignored. See the manual for more information.", Project.MSG_VERBOSE);
    }
}

private void validateAssertions(CommandlineJava commandLine) {
    if (commandLine.getAssertions() != null && !fork) {
        log("Assertion statements are currently ignored in non-forked mode");
    }
}

private void validateFork(CommandlineJava commandLine) {
    if (fork) {
        validateForkMode(commandLine);
    } else {
        validateNonForkMode(commandLine);
    }
}

private void validateForkMode(CommandlineJava commandLine) {
    if (perm != null) {
        log("Permissions can not be set this way in forked mode.", Project.MSG_WARN);
    }
    log(commandLine.describeCommand(), Project.MSG_VERBOSE);
}

private void validateNonForkMode(CommandlineJava commandLine) {
    if (commandLine.getVmCommand().size() > 1) {
        log("JVM args ignored when same JVM is used.", Project.MSG_WARN);
    }
    if (dir != null) {
        log("Working directory ignored when same JVM is used.", Project.MSG_WARN);
    }
    if (newEnvironment || null != env.getVariables()) {
        log("Changes to environment variables are ignored when same JVM is used.", Project.MSG_WARN);
    }
    if (commandLine.getBootclasspath() != null) {
        log("bootclasspath ignored when same JVM is used.", Project.MSG_WARN);
    }
    if (perm == null) {
        perm = new Permissions(true);
        log("running " + commandLine.getClassname() + " with default permissions (exit forbidden)", Project.MSG_VERBOSE);
    }
    log("Running in same VM " + commandLine.describeJavaCommand(), Project.MSG_VERBOSE);
}