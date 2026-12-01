public void execute() throws BuildException {
    Commandline commandline = createCommandline();
    OutputStream[] streams = new OutputStream[2];
    ExecuteStreamHandler streamHandler = createStreamHandler(streams);

    try {
        Execute executable = getExecute(commandline, streamHandler);
        log("Building the RPM based on the " + specFile + " file");
        handleResult(commandline, executable.execute());
    } catch (IOException e) {
        throw new BuildException(e, getLocation());
    } finally {
        FileUtils.close(streams[0]);
        FileUtils.close(streams[1]);
    }
}

private Commandline createCommandline() {
    Commandline commandline = new Commandline();
    commandline.setExecutable(getRpmBuildCommand());

    if (topDir != null) {
        addArgument(commandline, "--define");
        addArgument(commandline, "_topdir " + topDir);
    }

    commandline.createArgument().setLine(command);
    addOptionalArgument(commandline, cleanBuildDir, "--clean");
    addOptionalArgument(commandline, removeSpec, "--rmspec");
    addOptionalArgument(commandline, removeSource, "--rmsource");
    addArgument(commandline, "SPECS/" + specFile);

    return commandline;
}

private String getRpmBuildCommand() {
    return rpmBuildCommand == null ? guessRpmBuildCommand() : rpmBuildCommand;
}

private void addOptionalArgument(Commandline commandline,
                                 boolean enabled,
                                 String value) {
    if (enabled) {
        addArgument(commandline, value);
    }
}

private void addArgument(Commandline commandline, String value) {
    commandline.createArgument().setValue(value);
}

private ExecuteStreamHandler createStreamHandler(OutputStream[] streams)
    throws BuildException {
    if (output == null && error == null) {
        return createLogStreamHandler();
    }

    try {
        streams[0] = createOutputStream(output, getOutputLogLevel());
        streams[1] = createOutputStream(error, getErrorLogLevel());
        return new PumpStreamHandler(streams[0], streams[1]);
    } catch (IOException e) {
        FileUtils.close(streams[0]);
        FileUtils.close(streams[1]);
        throw new BuildException(e, getLocation());
    }
}

private ExecuteStreamHandler createLogStreamHandler() {
    return new LogStreamHandler(this, getOutputLogLevel(),
                                 getErrorLogLevel());
}

private OutputStream createOutputStream(File file, int logLevel)
    throws IOException {
    if (file == null) {
        return new LogOutputStream(this, logLevel);
    }

    return new PrintStream(
        new BufferedOutputStream(new FileOutputStream(file)));
}

private int getOutputLogLevel() {
    return quiet ? Project.MSG_DEBUG : Project.MSG_INFO;
}

private int getErrorLogLevel() {
    return quiet ? Project.MSG_DEBUG : Project.MSG_WARN;
}

private void handleResult(Commandline commandline, int returnCode)
    throws BuildException {
    if (!Execute.isFailure(returnCode)) {
        return;
    }

    String message = "'" + commandline.getExecutable()
        + "' failed with exit code " + returnCode;

    if (failOnError) {
        throw new BuildException(message);
    }

    log(message, Project.MSG_ERR);
}