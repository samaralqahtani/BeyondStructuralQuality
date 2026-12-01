protected void runCommand(Commandline toExecute) throws BuildException {
    Environment environment = createEnvironment();
    Execute execute = createExecute(toExecute, environment);

    try {
        executeCommand(execute);
    } catch (Exception e) {
        handleCommandException(e);
    }
}

private Environment createEnvironment() {
    Environment environment = new Environment();

    configurePort(environment);
    configurePassFile(environment);
    addEnvironmentVariable(environment, "CVS_RSH", cvsRsh);

    return environment;
}

private void configurePort(Environment environment) {
    if (port <= 0) {
        return;
    }

    String portValue = String.valueOf(port);
    addEnvironmentVariable(environment, "CVS_CLIENT_PORT", portValue);
    addEnvironmentVariable(environment, "CVS_PSERVER_PORT", portValue);
}

private void configurePassFile(Environment environment) {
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

    addEnvironmentVariable(environment, "CVS_PASSFILE",
                           String.valueOf(passFile));
    log("Using cvs passfile: " + String.valueOf(passFile),
        Project.MSG_VERBOSE);
}

private void useDefaultPassFileIfAvailable() {
    if (passFile != null) {
        return;
    }

    String home = System.getProperty(
        "cygwin.user.home", System.getProperty("user.home"));
    File defaultPassFile =
        new File(home + File.separatorChar + ".cvspass");

    if (defaultPassFile.exists()) {
        setPassfile(defaultPassFile);
    }
}

private void logIgnoredPassFile(String reason) {
    log("cvs passfile: " + String.valueOf(passFile)
        + " ignored as " + reason, Project.MSG_WARN);
}

private void addEnvironmentVariable(Environment environment,
                                    String key, String value) {
    if (value == null) {
        return;
    }

    Environment.Variable variable = new Environment.Variable();
    variable.setKey(key);
    variable.setValue(value);
    environment.addVariable(variable);
}

private Execute createExecute(Commandline commandline,
                              Environment environment) {
    Execute execute = new Execute(getExecuteStreamHandler(), null);
    execute.setAntRun(getProject());
    execute.setWorkingDirectory(getWorkingDirectory());
    execute.setCommandline(commandline.getCommandline());
    execute.setEnvironment(environment.getVariables());
    return execute;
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

private void executeCommand(Execute execute) throws IOException {
    String actualCommandLine = executeToString(execute);
    log(actualCommandLine, Project.MSG_VERBOSE);

    int returnCode = execute.execute();
    log("retCode=" + returnCode, Project.MSG_DEBUG);

    if (failOnError && Execute.isFailure(returnCode)) {
        throw new BuildException(
            "cvs exited with error code " + returnCode
            + StringUtils.LINE_SEP
            + "Command line was [" + actualCommandLine + "]",
            getLocation());
    }
}

private void handleCommandException(Exception exception)
    throws BuildException {
    if (failOnError) {
        rethrowCommandException(exception);
    }

    Throwable cause = exception;
    if (exception instanceof BuildException
        && exception.getCause() != null) {
        cause = exception.getCause();
    }

    log("Caught exception: " + cause.getMessage(), Project.MSG_WARN);
}

private void rethrowCommandException(Exception exception)
    throws BuildException {
    if (exception instanceof BuildException) {
        throw (BuildException) exception;
    }

    throw new BuildException(exception, getLocation());
}