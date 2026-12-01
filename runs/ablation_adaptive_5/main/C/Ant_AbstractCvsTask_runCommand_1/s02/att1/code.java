protected void runCommand(Commandline toExecute) throws BuildException {
    Environment environment = createEnvironment();
    Execute execute = createExecute(toExecute, environment);

    try {
        executeCommand(execute);
    } catch (BuildException e) {
        handleBuildException(e);
    } catch (Exception e) {
        handleCommandException(e);
    }
}

private Environment createEnvironment() {
    Environment environment = new Environment();

    addPortVariables(environment);
    configurePassFile(environment);
    addEnvironmentVariable(environment, "CVS_RSH", cvsRsh);

    return environment;
}

private void addPortVariables(Environment environment) {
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

    if (passFile.isFile() && passFile.canRead()) {
        addEnvironmentVariable(
            environment, "CVS_PASSFILE", String.valueOf(passFile));
        log("Using cvs passfile: " + String.valueOf(passFile),
            Project.MSG_VERBOSE);
        return;
    }

    logInvalidPassFile();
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

private void logInvalidPassFile() {
    String reason = passFile.canRead()
        ? "it is not a file"
        : "it is not readable";

    log("cvs passfile: " + String.valueOf(passFile)
        + " ignored as " + reason, Project.MSG_WARN);
}

private void addEnvironmentVariable(Environment environment,
                                    String key,
                                    String value) {
    if (value == null) {
        return;
    }

    Environment.Variable variable = new Environment.Variable();
    variable.setKey(key);
    variable.setValue(value);
    environment.addVariable(variable);
}

private Execute createExecute(Commandline toExecute,
                              Environment environment) {
    Execute execute = new Execute(getExecuteStreamHandler(), null);
    execute.setAntRun(getProject());
    execute.setWorkingDirectory(getWorkingDirectory());
    execute.setCommandline(toExecute.getCommandline());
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

private void handleBuildException(BuildException exception) {
    if (failOnError) {
        throw exception;
    }

    Throwable cause = exception.getCause();
    logException(cause == null ? exception : cause);
}

private void handleCommandException(Exception exception) {
    if (failOnError) {
        throw new BuildException(exception, getLocation());
    }

    logException(exception);
}

private void logException(Throwable exception) {
    log("Caught exception: " + exception.getMessage(), Project.MSG_WARN);
}