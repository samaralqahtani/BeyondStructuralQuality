public void execute() throws BuildException {
    Commandline commandline = createCommandline();
    OutputStream[] streams = new OutputStream[2];

    try {
        ExecuteStreamHandler handler = createStreamHandler(streams);
        runCommand(commandline, handler);
    } catch (IOException e) {
        throw new BuildException(e, getLocation());
    } finally {
        FileUtils.close(streams[0]);
        FileUtils.close(streams[1]);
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
    addOptionalArgument(commandline, cleanBuildDir, "--clean");
    addOptionalArgument(commandline, removeSpec, "--rmspec");
    addOptionalArgument(commandline, removeSource, "--rmsource");
    commandline.createArgument().setValue("SPECS/" + specFile);

    return commandline;
}

private void addOptionalArgument(Commandline commandline,
                                 boolean enabled,
                                 String argument) {
    if (enabled) {
        commandline.createArgument().setValue(argument);
    }
}

private ExecuteStreamHandler createStreamHandler(OutputStream[] streams)
    throws IOException {

    if (output == null && error == null) {
        return new LogStreamHandler(this, getOutputLogLevel(),
                                    getErrorLogLevel());
    }

    streams[0] = createOutputStream(output, getOutputLogLevel());
    streams[1] = createOutputStream(error, getErrorLogLevel());

    return new PumpStreamHandler(streams[0], streams[1]);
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

private void runCommand(Commandline commandline,
                        ExecuteStreamHandler handler)
    throws IOException {

    Execute executable = getExecute(commandline, handler);

    log("Building the RPM based on the " + specFile + " file");
    int returnCode = executable.execute();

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