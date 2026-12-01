protected void runCommand(Commandline toExecute) throws BuildException {
    Environment environment = createEnvironment();
    Execute executable = createExecutable(toExecute, environment);

    try {
        executeCommand(executable);
    } catch (Exception exception) {
        handleCommandFailure(exception);
    }
}

private Environment createEnvironment() {
    Environment environment = new Environment();

    addPortVariables(environment);
    addPassFileVariable(environment);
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

private void addPassFileVariable(Environment environment) {
    resolveDefaultPassFile();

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

private void resolveDefaultPassFile() {
    if (passFile != null) {
        return;
    }

    String userHome = System.getProperty(
        "cygwin.user.home",
        System.getProperty("user.home"));

    File defaultPassFile = new File(userHome, ".cvspass");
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
        Commandline commandline, Environment environment) {
    Execute executable = new Execute(getExecuteStreamHandler(), null);
    executable.setAntRun(getProject());
    executable.setWorkingDirectory(resolveDestination());
    executable.setCommandline(commandline.getCommandline());
    executable.setEnvironment(environment.getVariables());
    return executable;
}

private File resolveDestination() {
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
            "cvs exited with error code " + returnCode
                + StringUtils.LINE_SEP
                + "Command line was [" + actualCommandLine + "]",
            getLocation());
    }
}

private void handleCommandFailure(Exception exception) {
    if (failOnError) {
        if (exception instanceof BuildException) {
            throw (BuildException) exception;
        }
        throw new BuildException(exception, getLocation());
    }

    Throwable cause = exception;
    if (exception instanceof BuildException && exception.getCause() != null) {
        cause = exception.getCause();
    }

    log("Caught exception: " + cause.getMessage(), Project.MSG_WARN);
}