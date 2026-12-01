public void execute() throws BuildException {
    Commandline commandLine = createCommandLine();
    StreamConfiguration streams = createStreamConfiguration();

    try {
        executeCommand(commandLine, streams.getHandler());
    } finally {
        streams.close();
    }
}

private Commandline createCommandLine() {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(rpmBuildCommand == null
            ? guessRpmBuildCommand()
            : rpmBuildCommand);

    if (topDir != null) {
        addArgument(commandLine, "--define");
        addArgument(commandLine, "_topdir " + topDir);
    }

    commandLine.createArgument().setLine(command);
    addOptionalArgument(commandLine, cleanBuildDir, "--clean");
    addOptionalArgument(commandLine, removeSpec, "--rmspec");
    addOptionalArgument(commandLine, removeSource, "--rmsource");
    addArgument(commandLine, "SPECS/" + specFile);

    return commandLine;
}

private void addOptionalArgument(
        Commandline commandLine, boolean enabled, String argument) {
    if (enabled) {
        addArgument(commandLine, argument);
    }
}

private void addArgument(Commandline commandLine, String argument) {
    commandLine.createArgument().setValue(argument);
}

private StreamConfiguration createStreamConfiguration() {
    if (output == null && error == null) {
        return new StreamConfiguration(new LogStreamHandler(
                this,
                quiet ? Project.MSG_DEBUG : Project.MSG_INFO,
                quiet ? Project.MSG_DEBUG : Project.MSG_WARN));
    }

    OutputStream outputStream = null;
    OutputStream errorStream = null;

    try {
        outputStream = output == null
                ? createLogOutputStream(Project.MSG_INFO)
                : createFileOutputStream(output);

        errorStream = error == null
                ? createLogOutputStream(Project.MSG_WARN)
                : createFileOutputStream(error);

        return new StreamConfiguration(
                new PumpStreamHandler(outputStream, errorStream),
                outputStream,
                errorStream);
    } catch (BuildException e) {
        FileUtils.close(outputStream);
        FileUtils.close(errorStream);
        throw e;
    }
}

private OutputStream createLogOutputStream(int normalLogLevel) {
    return new LogOutputStream(
            this,
            quiet ? Project.MSG_DEBUG : normalLogLevel);
}

private OutputStream createFileOutputStream(File file) {
    try {
        return new PrintStream(
                new BufferedOutputStream(new FileOutputStream(file)));
    } catch (IOException e) {
        throw new BuildException(e, getLocation());
    }
}

private void executeCommand(
        Commandline commandLine, ExecuteStreamHandler streamHandler) {
    Execute execute = getExecute(commandLine, streamHandler);

    try {
        log("Building the RPM based on the " + specFile + " file");
        int returnCode = execute.execute();

        if (Execute.isFailure(returnCode)) {
            handleFailure(commandLine, returnCode);
        }
    } catch (IOException e) {
        throw new BuildException(e, getLocation());
    }
}

private void handleFailure(Commandline commandLine, int returnCode) {
    String message = "'" + commandLine.getExecutable()
            + "' failed with exit code " + returnCode;

    if (failOnError) {
        throw new BuildException(message);
    }

    log(message, Project.MSG_ERR);
}

private static final class StreamConfiguration {
    private final ExecuteStreamHandler handler;
    private final OutputStream outputStream;
    private final OutputStream errorStream;

    private StreamConfiguration(ExecuteStreamHandler handler) {
        this(handler, null, null);
    }

    private StreamConfiguration(
            ExecuteStreamHandler handler,
            OutputStream outputStream,
            OutputStream errorStream) {
        this.handler = handler;
        this.outputStream = outputStream;
        this.errorStream = errorStream;
    }

    private ExecuteStreamHandler getHandler() {
        return handler;
    }

    private void close() {
        FileUtils.close(outputStream);
        FileUtils.close(errorStream);
    }
}