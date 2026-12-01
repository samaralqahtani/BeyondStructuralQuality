protected void runCommand(Commandline toExecute) throws BuildException {
    Environment environment = createCvsEnvironment();
    Execute executable = createExecutable(toExecute, environment);

    try {
        executeCommand(executable);
    } catch (BuildException e) {
        handleBuildException(e);
    } catch (Exception e) {
        handleExecutionException(e);
    }
}

private Environment createCvsEnvironment() {
    Environment environment = new Environment();

    configurePortEnvironment(environment);
    configurePassFileEnvironment(environment);
    addEnvironmentVariable(environment, "CVS_RSH", cvsRsh);

    return environment;
}

private void configurePortEnvironment(Environment environment) {
    if (port <= 0) {
        return;
    }

    String portValue = String.valueOf(port);
    addEnvironmentVariable(environment, "CVS_CLIENT_PORT", portValue);

    // Non-standard environment variable used by CVSNT, WinCVS, and others.
    addEnvironmentVariable(environment, "CVS_PSERVER_PORT", portValue);
}

private void configurePassFileEnvironment(Environment environment) {
    useDefaultPassFileIfAvailable();

    if (passFile == null) {
        return;
    }

    if (!passFile.canRead()) {
        logIgnoredPassFile("it is not readable");
        return;
    }

    if (!passFile.isFile()) {
        logIgnoredPassFile("it is not a file");
        return;
    }

    addEnvironmentVariable(environment, "CVS_PASSFILE", passFile);
    log("Using cvs passfile: " + passFile, Project.MSG_VERBOSE);
}

private void useDefaultPassFileIfAvailable() {
    if (passFile != null) {
        return;
    }

    String userHome = System.getProperty(
        "cygwin.user.home",
        System.getProperty("user.home"));

    File defaultPassFile =
        new File(userHome + File.separatorChar + ".cvspass");

    if (defaultPassFile.exists()) {
        setPassfile(defaultPassFile);
    }
}

private void logIgnoredPassFile(String reason) {
    log("cvs passfile: " + passFile + " ignored as " + reason,
        Project.MSG_WARN);
}

private void addEnvironmentVariable(
        Environment environment, String key, Object value) {
    if (value == null) {
        return;
    }

    Environment.Variable variable = new Environment.Variable();
    variable.setKey(key);
    variable.setValue(String.valueOf(value));
    environment.addVariable(variable);
}

private Execute createExecutable(
        Commandline command, Environment environment) {
    Execute executable = new Execute(getExecuteStreamHandler(), null);
    executable.setAntRun(getProject());
    executable.setWorkingDirectory(getWorkingDirectory());
    executable.setCommandline(command.getCommandline());
    executable.setEnvironment(environment.getVariables());
    return executable;
}

private File getWorkingDirectory() {
    if (dest == null) {
        dest = getProject().getBaseDir();
    }

    if (!dest.exists()) {
        dest.mkdirs();
    }

    return dest;
}

private void executeCommand(Execute executable) throws Exception {
    String actualCommandLine = executeToString(executable);
    log(actualCommandLine, Project.MSG_VERBOSE);

    int returnCode = executable.execute();
    log("retCode=" + returnCode, Project.MSG_DEBUG);

    if (failOnError && Execute.isFailure(returnCode)) {
        throw new BuildException(
            "cvs exited with error code "
                + returnCode
                + StringUtils.LINE_SEP
                + "Command line was ["
                + actualCommandLine
                + "]",
            getLocation());
    }
}

private void handleBuildException(BuildException exception) {
    if (failOnError) {
        throw exception;
    }

    Throwable cause = exception.getCause();
    logCaughtException(cause == null ? exception : cause);
}

private void handleExecutionException(Exception exception) {
    if (failOnError) {
        throw new BuildException(exception, getLocation());
    }

    logCaughtException(exception);
}

private void logCaughtException(Throwable exception) {
    log("Caught exception: " + exception.getMessage(), Project.MSG_WARN);
}