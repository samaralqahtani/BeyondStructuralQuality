public void execute() throws BuildException {
    Commandline toExecute = setupCommandline();
    ExecuteStreamHandler streamhandler = setupStreamHandler();
    Execute exe = getExecute(toExecute, streamhandler);
    executeCommand(toExecute, exe);
}

private Commandline setupCommandline() {
    Commandline toExecute = new Commandline();
    toExecute.setExecutable(rpmBuildCommand == null ? guessRpmBuildCommand() : rpmBuildCommand);
    if (topDir != null) {
        toExecute.createArgument().setValue("--define");
        toExecute.createArgument().setValue("_topdir " + topDir);
    }
    toExecute.createArgument().setLine(command);
    if (cleanBuildDir) toExecute.createArgument().setValue("--clean");
    if (removeSpec) toExecute.createArgument().setValue("--rmspec");
    if (removeSource) toExecute.createArgument().setValue("--rmsource");
    toExecute.createArgument().setValue("SPECS/" + specFile);
    return toExecute;
}

private ExecuteStreamHandler setupStreamHandler() throws BuildException {
    ExecuteStreamHandler streamhandler;
    OutputStream outputstream = null;
    OutputStream errorstream = null;
    if (error == null && output == null) {
        streamhandler = !quiet ? new LogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN) 
                               : new LogStreamHandler(this, Project.MSG_DEBUG, Project.MSG_DEBUG);
    } else {
        outputstream = setupOutputStream(outputstream);
        errorstream = setupErrorStream(errorstream);
        streamhandler = new PumpStreamHandler(outputstream, errorstream);
    }
    return streamhandler;
}

private OutputStream setupOutputStream(OutputStream outputstream) throws BuildException {
    if (output != null) {
        outputstream = createBufferedPrintStream(output);
    } else if (!quiet) {
        outputstream = new LogOutputStream(this, Project.MSG_INFO);
    } else {
        outputstream = new LogOutputStream(this, Project.MSG_DEBUG);
    }
    return outputstream;
}

private OutputStream setupErrorStream(OutputStream errorstream) throws BuildException {
    if (error != null) {
        errorstream = createBufferedPrintStream(error);
    } else if (!quiet) {
        errorstream = new LogOutputStream(this, Project.MSG_WARN);
    } else {
        errorstream = new LogOutputStream(this, Project.MSG_DEBUG);
    }
    return errorstream;
}

private OutputStream createBufferedPrintStream(File file) throws BuildException {
    try {
        return new PrintStream(new BufferedOutputStream(new FileOutputStream(file)));
    } catch (IOException e) {
        throw new BuildException(e, getLocation());
    }
}

private void executeCommand(Commandline toExecute, Execute exe) throws BuildException {
    try {
        log("Building the RPM based on the " + specFile + " file");
        int returncode = exe.execute();
        if (Execute.isFailure(returncode)) {
            handleCommandFailure(toExecute, returncode);
        }
    } catch (IOException e) {
        throw new BuildException(e, getLocation());
    } finally {
        FileUtils.close(outputstream);
        FileUtils.close(errorstream);
    }
}

private void handleCommandFailure(Commandline toExecute, int returncode) throws BuildException {
    String msg = "'" + toExecute.getExecutable() + "' failed with exit code " + returncode;
    if (failOnError) {
        throw new BuildException(msg);
    }
    log(msg, Project.MSG_ERR);
}