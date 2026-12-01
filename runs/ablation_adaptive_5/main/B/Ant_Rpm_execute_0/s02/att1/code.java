public void execute() throws BuildException {
    Commandline commandline = createCommandline();
    StreamConfiguration streams = createStreamConfiguration();
    Execute executable = getExecute(commandline, streams.handler);

    try {
        log("Building the RPM based on the " + specFile + " file");
        handleResult(commandline, executable.execute());
    } catch (IOException e) {
        throw new BuildException(e, getLocation());
    } finally {
        streams.close();
    }
}

private Commandline createCommandline() {
    Commandline commandline = new Commandline();

    commandline.setExecutable(rpmBuildCommand == null
                              ? guessRpmBuildCommand()
                              : rpmBuildCommand);

    if (topDir != null) {
        commandline.createArgument().setValue("--define");
        commandline.createArgument().setValue("_topdir " + topDir);
    }

    commandline.createArgument().setLine(command);
    addOption(commandline, cleanBuildDir, "--clean");
    addOption(commandline, removeSpec, "--rmspec");
    addOption(commandline, removeSource, "--rmsource");
    commandline.createArgument().setValue("SPECS/" + specFile);

    return commandline;
}

private void addOption(Commandline commandline, boolean enabled,
                       String option) {
    if (enabled) {
        commandline.createArgument().setValue(option);
    }
}

private StreamConfiguration createStreamConfiguration()
    throws BuildException {

    if (output == null && error == null) {
        int outputLevel = quiet ? Project.MSG_DEBUG : Project.MSG_INFO;
        int errorLevel = quiet ? Project.MSG_DEBUG : Project.MSG_WARN;
        ExecuteStreamHandler handler =
            new LogStreamHandler(this, outputLevel, errorLevel);
        return new StreamConfiguration(handler, null, null);
    }

    OutputStream outputStream = null;
    OutputStream errorStream = null;

    try {
        outputStream = createOutputStream(
            output, quiet ? Project.MSG_DEBUG : Project.MSG_INFO);
        errorStream = createOutputStream(
            error, quiet ? Project.MSG_DEBUG : Project.MSG_WARN);

        ExecuteStreamHandler handler =
            new PumpStreamHandler(outputStream, errorStream);
        return new StreamConfiguration(handler, outputStream, errorStream);
    } catch (IOException e) {
        FileUtils.close(outputStream);
        FileUtils.close(errorStream);
        throw new BuildException(e, getLocation());
    }
}

private OutputStream createOutputStream(File file, int logLevel)
    throws IOException {

    if (file == null) {
        return new LogOutputStream(this, logLevel);
    }

    BufferedOutputStream buffered =
        new BufferedOutputStream(new FileOutputStream(file));
    return new PrintStream(buffered);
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
    private final ExecuteStreamHandler handler;
    private final OutputStream outputStream;
    private final OutputStream errorStream;

    StreamConfiguration(ExecuteStreamHandler handler,
                        OutputStream outputStream,
                        OutputStream errorStream) {
        this.handler = handler;
        this.outputStream = outputStream;
        this.errorStream = errorStream;
    }

    void close() {
        FileUtils.close(outputStream);
        FileUtils.close(errorStream);
    }
}