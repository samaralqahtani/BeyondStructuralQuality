public void execute() throws BuildException {
    Commandline toExecute = setupCommandline();
    ExecuteStreamHandler streamhandler = setupStreamHandler();

    Execute exe = getExecute(toExecute, streamhandler);
    try {
        log("Building the RPM based on the " + specFile + " file");
        int returncode = exe.execute();
        handleExecutionReturnCode(returncode, toExecute);
    } catch (IOException e) {
        throw new BuildException(e, getLocation());
    } finally {
        FileUtils.close(outputstream);
        FileUtils.close(errorstream);
    }
}

private Commandline setupCommandline() {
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

private ExecuteStreamHandler setupStreamHandler() throws BuildException {
    ExecuteStreamHandler streamhandler = null;
    OutputStream outputstream = null;
    OutputStream errorstream = null;

    if (error == null && output == null) {
        streamhandler = setupLogStreamHandler();
    } else {
        outputstream = setupOutputStream(output);
        errorstream = setupOutputStream(error);
        streamhandler = new PumpStreamHandler(outputstream, errorstream);
    }

    return streamhandler;
}

private ExecuteStreamHandler setupLogStreamHandler() {
    return new LogStreamHandler(this, quiet ? Project.MSG_DEBUG : Project.MSG_INFO, quiet ? Project.MSG_DEBUG : Project.MSG_WARN);
}

private OutputStream setupOutputStream(File file) throws BuildException {
    if (file != null) {
        try {
            BufferedOutputStream bos = new BufferedOutputStream(new FileOutputStream(file));
            return new PrintStream(bos);
        } catch (IOException e) {
            throw new BuildException(e, getLocation());
        }
    } else {
        return new LogOutputStream(this, quiet ? Project.MSG_DEBUG : Project.MSG_INFO);
    }
}

private void handleExecutionReturnCode(int returncode, Commandline toExecute) throws BuildException {
    if (Execute.isFailure(returncode)) {
        String msg = "'" + toExecute.getExecutable() + "' failed with exit code " + returncode;
        if (failOnError) {
            throw new BuildException(msg);
        }
        log(msg, Project.MSG_ERR);
    }
}