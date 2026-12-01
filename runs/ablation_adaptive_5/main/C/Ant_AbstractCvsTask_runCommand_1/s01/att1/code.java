protected void runCommand(Commandline toExecute) throws BuildException {
    Environment environment = createEnvironment();
    Execute executable = createExecutable(toExecute, environment);

    try {
        executeCommand(executable);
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
    if (passFile == null) {
        File defaultPassFile = getDefaultPassFile();
        if (defaultPassFile.exists()) {
            setPassfile(defaultPassFile);
        }
    }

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

private File getDefaultPassFile() {
    String userHome = System.getProperty(
        "cygwin.user.home", System.getProperty("user.home"));
    return new File(userHome + File.separatorChar + ".cvspass");
}

private void logIgnoredPassFile(String reason) {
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

private Execute createExecutable(Commandline commandline,
                                 Environment environment) {
    Execute executable = new Execute(getExecuteStreamHandler(), null);
    executable.setAntRun(getProject());

    if (dest == null) {
        dest = getProject().getBaseDir();
    }
    if (!dest.exists()) {
        dest.mkdirs();
    }

    executable.setWorkingDirectory(dest);
    executable.setCommandline(commandline.getCommandline());
    executable.setEnvironment(environment.getVariables());
    return executable;
}

private void executeCommand(Execute executable) throws IOException {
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

private void handleCommandException(Exception exception)
    throws BuildException {
    if (failOnError) {
        if (exception instanceof BuildException) {
            throw (BuildException) exception;
        }
        throw new BuildException(exception, getLocation());
    }

    Throwable cause = exception;
    if (exception instanceof BuildException
        && exception.getCause() != null) {
        cause = exception.getCause();
    }

    log("Caught exception: " + cause.getMessage(), Project.MSG_WARN);
}