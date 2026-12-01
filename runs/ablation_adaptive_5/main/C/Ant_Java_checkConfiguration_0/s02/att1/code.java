protected void checkConfiguration() throws BuildException {
    CommandlineJava commandLine = getCommandLine();

    validateCommandLine(commandLine);
    warnAboutIgnoredClasspath(commandLine);
    validateSpawnConfiguration();
    warnAboutIgnoredAssertions(commandLine);

    if (fork) {
        configureForkedExecution(commandLine);
    } else {
        configureInVmExecution(commandLine);
    }

    setupRedirector();
}

private void validateCommandLine(CommandlineJava commandLine)
        throws BuildException {
    if (commandLine.getClassname() == null && commandLine.getJar() == null) {
        throw new BuildException("Classname must not be null.");
    }

    if (!fork && commandLine.getJar() != null) {
        throw new BuildException(
            "Cannot execute a jar in non-forked mode."
            + " Please set fork='true'. ");
    }

    if (spawn && !fork) {
        throw new BuildException(
            "Cannot spawn a java process in non-forked mode."
            + " Please set fork='true'. ");
    }
}

private void warnAboutIgnoredClasspath(CommandlineJava commandLine) {
    if (commandLine.getClasspath() != null && commandLine.getJar() != null) {
        log("When using 'jar' attribute classpath-settings are ignored. "
            + "See the manual for more information.", Project.MSG_VERBOSE);
    }
}

private void validateSpawnConfiguration() throws BuildException {
    if (!spawn || !incompatibleWithSpawn) {
        return;
    }

    getProject().log("spawn does not allow attributes related to input, "
        + "output, error, result", Project.MSG_ERR);
    getProject().log("spawn also does not allow timeout", Project.MSG_ERR);
    getProject().log("finally, spawn is not compatible "
        + "with a nested I/O <redirector>", Project.MSG_ERR);

    throw new BuildException("You have used an attribute "
        + "or nested element which is not compatible with spawn");
}

private void warnAboutIgnoredAssertions(CommandlineJava commandLine) {
    if (commandLine.getAssertions() != null && !fork) {
        log("Assertion statements are currently ignored in non-forked mode");
    }
}

private void configureForkedExecution(CommandlineJava commandLine) {
    if (perm != null) {
        log("Permissions can not be set this way in forked mode.",
            Project.MSG_WARN);
    }

    log(commandLine.describeCommand(), Project.MSG_VERBOSE);
}

private void configureInVmExecution(CommandlineJava commandLine) {
    warnAboutIgnoredJvmArguments(commandLine);
    warnAboutIgnoredWorkingDirectory();
    warnAboutIgnoredEnvironment();
    warnAboutIgnoredBootclasspath(commandLine);
    configureDefaultPermissions(commandLine);

    log("Running in same VM " + commandLine.describeJavaCommand(),
        Project.MSG_VERBOSE);
}

private void warnAboutIgnoredJvmArguments(CommandlineJava commandLine) {
    if (commandLine.getVmCommand().size() > 1) {
        log("JVM args ignored when same JVM is used.", Project.MSG_WARN);
    }
}

private void warnAboutIgnoredWorkingDirectory() {
    if (dir != null) {
        log("Working directory ignored when same JVM is used.",
            Project.MSG_WARN);
    }
}

private void warnAboutIgnoredEnvironment() {
    if (newEnvironment || env.getVariables() != null) {
        log("Changes to environment variables are ignored when same "
            + "JVM is used.", Project.MSG_WARN);
    }
}

private void warnAboutIgnoredBootclasspath(CommandlineJava commandLine) {
    if (commandLine.getBootclasspath() != null) {
        log("bootclasspath ignored when same JVM is used.", Project.MSG_WARN);
    }
}

private void configureDefaultPermissions(CommandlineJava commandLine) {
    if (perm != null) {
        return;
    }

    perm = new Permissions(true);
    log("running " + commandLine.getClassname()
        + " with default permissions (exit forbidden)", Project.MSG_VERBOSE);
}