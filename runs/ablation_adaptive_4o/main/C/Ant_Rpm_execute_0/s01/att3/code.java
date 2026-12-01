public void execute() throws BuildException {
    Commandline toExecute = buildCommandline();

    ExecuteStreamHandler streamHandler = null;
    OutputStream outputStream = null;
    OutputStream errorStream = null;

    try {
        if (error == null && output == null) {
            streamHandler = quiet
                ? new LogStreamHandler(this, Project.MSG_DEBUG, Project.MSG_DEBUG)
                : new LogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN);
        } else {
            outputStream = createOutputStream(output, quiet ? Project.MSG_DEBUG : Project.MSG_INFO);
            errorStream = createOutputStream(error, quiet ? Project.MSG_DEBUG : Project.MSG_WARN);
            streamHandler = new PumpStreamHandler(outputStream, errorStream);
        }

        Execute exe = getExecute(toExecute, streamHandler);

        log("Building the RPM based on the " + specFile + " file");
        int returnCode = exe.execute();
        handleExecutionResult(toExecute, returnCode);
    } catch (IOException e) {
        throw new BuildException(e, getLocation());
    } finally {
        FileUtils.close(outputStream);
        FileUtils.close(errorStream);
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

private OutputStream createOutputStream(File file, int logLevel) throws BuildException {
    if (file != null) {
        try {
            BufferedOutputStream bos = new BufferedOutputStream(new FileOutputStream(file));
            return new PrintStream(bos);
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