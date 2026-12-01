public void execute() throws BuildException {
    Commandline commandline = createCommandline();
    StreamConfiguration streams = new StreamConfiguration();

    try {
        ExecuteStreamHandler streamHandler = createStreamHandler(streams);
        Execute execute = getExecute(commandline, streamHandler);

        log("Building the RPM based on the " + specFile + " file");
        handleResult(commandline, execute.execute());
    } catch (IOException e) {
        throw new BuildException(e, getLocation());
    } finally {
        streams.close();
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
    if (rpmBuildCommand != null) {
        return rpmBuildCommand;
    }
    return guessRpmBuildCommand();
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

private ExecuteStreamHandler createStreamHandler(
        StreamConfiguration streams) throws IOException {
    if (output == null && error == null) {
        return new LogStreamHandler(this, getOutputLogLevel(),
                                    getErrorLogLevel());
    }

    streams.output = createStream(output, getOutputLogLevel());
    streams.error = createStream(error, getErrorLogLevel());
    return new PumpStreamHandler(streams.output, streams.error);
}

private OutputStream createStream(File file, int logLevel)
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

private static class StreamConfiguration {
    private OutputStream output;
    private OutputStream error;

    private void close() {
        FileUtils.close(output);
        FileUtils.close(error);
    }
}