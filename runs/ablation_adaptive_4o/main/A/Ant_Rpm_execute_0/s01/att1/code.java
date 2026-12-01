public void execute() throws BuildException {
    Commandline toExecute = prepareCommandline();
    ExecuteStreamHandler streamHandler = prepareStreamHandler();

    Execute exe = getExecute(toExecute, streamHandler);
    try {
        log("Building the RPM based on the " + specFile + " file");
        int returnCode = exe.execute();
        handleExecutionResult(toExecute, returnCode);
    } catch (IOException e) {
        throw new BuildException(e, getLocation());
    } finally {
        closeStreams(streamHandler);
    }
}

private Commandline prepareCommandline() {
    Commandline toExecute = new Commandline();
    toExecute.setExecutable(rpmBuildCommand == null ? guessRpmBuildCommand() : rpmBuildCommand);

    if (topDir != null) {
        toExecute.createArgument().setValue("--define");
        toExecute.createArgument().setValue("_topdir " + topDir);
    }

    toExecute.createArgument().setLine(command);

    if (cleanBuildDir) {
        toExecute.createArgument().setValue("--clean");
    }
    if (removeSpec) {
        toExecute.createArgument().setValue("--rmspec");
    }
    if (removeSource) {
        toExecute.createArgument().setValue("--rmsource");
    }

    toExecute.createArgument().setValue("SPECS/" + specFile);
    return toExecute;
}

private ExecuteStreamHandler prepareStreamHandler() throws BuildException {
    if (error == null && output == null) {
        return quiet ? new LogStreamHandler(this, Project.MSG_DEBUG, Project.MSG_DEBUG)
                     : new LogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN);
    }

    OutputStream outputStream = prepareOutputStream(output, quiet ? Project.MSG_DEBUG : Project.MSG_INFO);
    OutputStream errorStream = prepareOutputStream(error, quiet ? Project.MSG_DEBUG : Project.MSG_WARN);

    return new PumpStreamHandler(outputStream, errorStream);
}

private OutputStream prepareOutputStream(File file, int logLevel) throws BuildException {
    if (file != null) {
        try {
            return new PrintStream(new BufferedOutputStream(new FileOutputStream(file)));
        } catch (IOException e) {
            throw new BuildException(e, getLocation());
        }
    }
    return new LogOutputStream(this, logLevel);
}

private void handleExecutionResult(Commandline toExecute, int returnCode) throws BuildException {
    if (Execute.isFailure(returnCode)) {
        String msg = "'" + toExecute.getExecutable() + "' failed with exit code " + returnCode;
        if (failOnError) {
            throw new BuildException(msg);
        }
        log(msg, Project.MSG_ERR);
    }
}

private void closeStreams(ExecuteStreamHandler streamHandler) {
    if (streamHandler instanceof PumpStreamHandler) {
        PumpStreamHandler pumpStreamHandler = (PumpStreamHandler) streamHandler;
        FileUtils.close(pumpStreamHandler.getOut());
        FileUtils.close(pumpStreamHandler.getErr());
    }
}