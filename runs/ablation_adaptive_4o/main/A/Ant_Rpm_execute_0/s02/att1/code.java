public void execute() throws BuildException {
    Commandline toExecute = buildCommandline();
    ExecuteStreamHandler streamHandler = createStreamHandler();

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

private Commandline buildCommandline() {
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

private ExecuteStreamHandler createStreamHandler() throws BuildException {
    if (error == null && output == null) {
        return createDefaultStreamHandler();
    } else {
        return createCustomStreamHandler();
    }
}

private ExecuteStreamHandler createDefaultStreamHandler() {
    if (!quiet) {
        return new LogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN);
    } else {
        return new LogStreamHandler(this, Project.MSG_DEBUG, Project.MSG_DEBUG);
    }
}

private ExecuteStreamHandler createCustomStreamHandler() throws BuildException {
    OutputStream outputStream = createOutputStream(output, !quiet ? Project.MSG_INFO : Project.MSG_DEBUG);
    OutputStream errorStream = createOutputStream(error, !quiet ? Project.MSG_WARN : Project.MSG_DEBUG);
    return new PumpStreamHandler(outputStream, errorStream);
}

private OutputStream createOutputStream(File file, int logLevel) throws BuildException {
    if (file != null) {
        try {
            BufferedOutputStream bos = new BufferedOutputStream(new FileOutputStream(file));
            return new PrintStream(bos);
        } catch (IOException e) {
            throw new BuildException(e, getLocation());
        }
    } else {
        return new LogOutputStream(this, logLevel);
    }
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