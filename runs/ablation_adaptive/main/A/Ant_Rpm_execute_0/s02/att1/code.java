public void execute() throws BuildException {
    Commandline toExecute = setupCommandline();

    ExecuteStreamHandler streamhandler = setupStreamHandler();

    executeCommand(toExecute, streamhandler);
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
    ExecuteStreamHandler streamhandler;
    OutputStream outputstream = null;
    OutputStream errorstream = null;

    if (error == null && output == null) {
        streamhandler = setupLogStreamHandler();
    } else {
        outputstream = setupOutputStream(output, Project.MSG_INFO);
        errorstream = setupOutputStream(error, Project.MSG_WARN);
        streamhandler = new PumpStreamHandler(outputstream, errorstream);
    }

    return streamhandler;
}

private ExecuteStreamHandler setupLogStreamHandler() {
    return new LogStreamHandler(this, !quiet ? Project.MSG_INFO : Project.MSG_DEBUG,
            !quiet ? Project.MSG_WARN : Project.MSG_DEBUG);
}

private OutputStream setupOutputStream(File file, int level) throws BuildException {
    if (file != null) {
        try {
            return new PrintStream(new BufferedOutputStream(new FileOutputStream(file)));
        } catch (IOException e) {
            throw new BuildException(e, getLocation());
        }
    } else {
        return new LogOutputStream(this, !quiet ? level : Project.MSG_DEBUG);
    }
}

private void executeCommand(Commandline toExecute, ExecuteStreamHandler streamhandler) throws BuildException {
    Execute exe = getExecute(toExecute, streamhandler);
    try {
        log("Building the RPM based on the " + specFile + " file");
        int returncode = exe.execute();
        if (Execute.isFailure(returncode)) {
            handleFailure(toExecute, returncode);
        }
    } catch (IOException e) {
        throw new BuildException(e, getLocation());
    } finally {
        FileUtils.close(outputstream);
        FileUtils.close(errorstream);
    }
}

private void handleFailure(Commandline toExecute, int returncode) throws BuildException {
    String msg = "'" + toExecute.getExecutable() + "' failed with exit code " + returncode;
    if (failOnError) {
        throw new BuildException(msg);
    }
    log(msg, Project.MSG_ERR);
}