public void execute() throws BuildException {
    Commandline commandLine = createCommandLine();
    StreamHandlerResources streams = createStreamHandler();

    try {
        execute(commandLine, streams.handler);
    } finally {
        streams.close();
    }
}

private Commandline createCommandLine() {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(
        rpmBuildCommand == null ? guessRpmBuildCommand() : rpmBuildCommand
    );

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

private void addOptionalArgument(Commandline commandLine,
                                 boolean enabled,
                                 String argument) {
    if (enabled) {
        addArgument(commandLine, argument);
    }
}

private void addArgument(Commandline commandLine, String argument) {
    commandLine.createArgument().setValue(argument);
}

private StreamHandlerResources createStreamHandler() throws BuildException {
    if (output == null && error == null) {
        return new StreamHandlerResources(createLogStreamHandler(), null, null);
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

        return new StreamHandlerResources(
            new PumpStreamHandler(outputStream, errorStream),
            outputStream,
            errorStream
        );
    } catch (BuildException e) {
        FileUtils.close(outputStream);
        FileUtils.close(errorStream);
        throw e;
    }
}

private ExecuteStreamHandler createLogStreamHandler() {
    if (quiet) {
        return new LogStreamHandler(
            this,
            Project.MSG_DEBUG,
            Project.MSG_DEBUG
        );
    }

    return new LogStreamHandler(
        this,
        Project.MSG_INFO,
        Project.MSG_WARN
    );
}

private OutputStream createLogOutputStream(int normalLogLevel) {
    int logLevel = quiet ? Project.MSG_DEBUG : normalLogLevel;
    return new LogOutputStream(this, logLevel);
}

private OutputStream createFileOutputStream(File file) throws BuildException {
    try {
        return new PrintStream(
            new BufferedOutputStream(new FileOutputStream(file))
        );
    } catch (IOException e) {
        throw new BuildException(e, getLocation());
    }
}

private void execute(Commandline commandLine,
                     ExecuteStreamHandler streamHandler)
        throws BuildException {
    Execute executable = getExecute(commandLine, streamHandler);

    try {
        log("Building the RPM based on the " + specFile + " file");
        handleExitCode(commandLine, executable.execute());
    } catch (IOException e) {
        throw new BuildException(e, getLocation());
    }
}

private void handleExitCode(Commandline commandLine, int exitCode)
        throws BuildException {
    if (!Execute.isFailure(exitCode)) {
        return;
    }

    String message = "'" + commandLine.getExecutable()
        + "' failed with exit code " + exitCode;

    if (failOnError) {
        throw new BuildException(message);
    }

    log(message, Project.MSG_ERR);
}

private static final class StreamHandlerResources {
    private final ExecuteStreamHandler handler;
    private final OutputStream outputStream;
    private final OutputStream errorStream;

    private StreamHandlerResources(ExecuteStreamHandler handler,
                                   OutputStream outputStream,
                                   OutputStream errorStream) {
        this.handler = handler;
        this.outputStream = outputStream;
        this.errorStream = errorStream;
    }

    private void close() {
        FileUtils.close(outputStream);
        FileUtils.close(errorStream);
    }
}