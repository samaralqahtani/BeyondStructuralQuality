public void execute() throws BuildException {
    Commandline toExecute = buildCommandLine();
    ExecuteStreamHandler streamHandler = createStreamHandler();
    
    executeCommand(toExecute, streamHandler);
}

private Commandline buildCommandLine() {
    Commandline toExecute = new Commandline();
    
    toExecute.setExecutable(rpmBuildCommand == null 
                           ? guessRpmBuildCommand() 
                           : rpmBuildCommand);
                           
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
        return createLogStreamHandler();
    } else {
        return createPumpStreamHandler();
    }
}

private ExecuteStreamHandler createLogStreamHandler() {
    if (!quiet) {
        return new LogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN);
    } else {
        return new LogStreamHandler(this, Project.MSG_DEBUG, Project.MSG_DEBUG);
    }
}

private ExecuteStreamHandler createPumpStreamHandler() throws BuildException {
    OutputStream outputStream = null;
    OutputStream errorStream = null;
    
    try {
        outputStream = createOutputStream();
        errorStream = createErrorStream();
        
        return new PumpStreamHandler(outputStream, errorStream);
    } catch (IOException e) {
        FileUtils.close(outputStream);
        FileUtils.close(errorStream);
        throw new BuildException(e, getLocation());
    }
}

private OutputStream createOutputStream() throws IOException {
    if (output != null) {
        return new PrintStream(
            new BufferedOutputStream(new FileOutputStream(output)));
    } else if (!quiet) {
        return new LogOutputStream(this, Project.MSG_INFO);
    } else {
        return new LogOutputStream(this, Project.MSG_DEBUG);
    }
}

private OutputStream createErrorStream() throws IOException {
    if (error != null) {
        return new PrintStream(
            new BufferedOutputStream(new FileOutputStream(error)));
    } else if (!quiet) {
        return new LogOutputStream(this, Project.MSG_WARN);
    } else {
        return new LogOutputStream(this, Project.MSG_DEBUG);
    }
}

private void executeCommand(Commandline toExecute, ExecuteStreamHandler streamHandler) 
    throws BuildException {
    
    OutputStream outputStream = null;
    OutputStream errorStream = null;
    
    try {
        Execute exe = getExecute(toExecute, streamHandler);
        
        if (streamHandler instanceof PumpStreamHandler) {
            PumpStreamHandler pumpHandler = (PumpStreamHandler) streamHandler;
            outputStream = pumpHandler.getOut();
            errorStream = pumpHandler.getErr();
        }
        
        log("Building the RPM based on the " + specFile + " file");
        int returnCode = exe.execute();
        
        if (Execute.isFailure(returnCode)) {
            handleExecutionFailure(toExecute, returnCode);
        }
    } catch (IOException e) {
        throw new BuildException(e, getLocation());
    } finally {
        FileUtils.close(outputStream);
        FileUtils.close(errorStream);
    }
}

private void handleExecutionFailure(Commandline toExecute, int returnCode) 
    throws BuildException {
    
    String msg = "'" + toExecute.getExecutable() 
        + "' failed with exit code " + returnCode;
        
    if (failOnError) {
        throw new BuildException(msg);
    }
    log(msg, Project.MSG_ERR);
}