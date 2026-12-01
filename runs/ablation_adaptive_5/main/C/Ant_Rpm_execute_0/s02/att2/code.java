public void execute() throws BuildException {
    Commandline commandline = createCommandline();
    OutputStream[] streams = new OutputStream[2];

    try {
        ExecuteStreamHandler handler = createStreamHandler(streams);
        Execute execute = getExecute(commandline, handler);

        log("Building the RPM based on the " + specFile + " file");
        checkReturnCode(commandline, execute.execute());
    } catch (IOException e) {
        throw new BuildException(e, getLocation());
    } finally {
        FileUtils.close(streams[0]);
        FileUtils.close(streams[1]);
    }
}

private Commandline createCommandline() {
    Commandline commandline = new Commandline();

    if (rpmBuildCommand == null) {
        commandline.setExecutable(guessRpmBuildCommand());
    } else {
        commandline.setExecutable(rpmBuildCommand);
    }

    addTopDirArguments(commandline);
    commandline.createArgument().setLine(command);
    addArgumentIfEnabled(commandline, cleanBuildDir, "--clean");
    addArgumentIfEnabled(commandline, removeSpec, "--rmspec");
    addArgumentIfEnabled(commandline, removeSource, "--rmsource");
    addArgument(commandline, "SPECS/" + specFile);

    return commandline;
}

private void addTopDirArguments(Commandline commandline) {
    if (topDir != null) {
        addArgument(commandline, "--define");
        addArgument(commandline, "_topdir " + topDir);
    }
}

private void addArgumentIfEnabled(Commandline commandline,
                                  boolean enabled,
                                  String argument) {
    if (enabled) {
        addArgument(commandline, argument);
    }
}

private void addArgument(Commandline commandline, String argument) {
    commandline.createArgument().setValue(argument);
}

private ExecuteStreamHandler createStreamHandler(OutputStream[] streams)
        throws IOException {
    int outputLevel = quiet ? Project.MSG_DEBUG : Project.MSG_INFO;
    int errorLevel = quiet ? Project.MSG_DEBUG : Project.MSG_WARN;

    if (output == null && error == null) {
        return new LogStreamHandler(this, outputLevel, errorLevel);
    }

    streams[0] = createOutputStream(output, outputLevel);
    streams[1] = createOutputStream(error, errorLevel);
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

private void checkReturnCode(Commandline commandline, int returnCode)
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