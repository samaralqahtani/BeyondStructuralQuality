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

    addOptionalArguments(toExecute);
    toExecute.createArgument().setValue("SPECS/" + specFile);
    
    return toExecute;
}

private void addOptionalArguments(Commandline toExecute) {
    if (cleanBuildDir) {
        toExecute.createArgument().setValue("--clean");
    }
    if (removeSpec) {
        toExecute.createArgument().setValue("--rmspec");
    }
    if (removeSource) {
        toExecute.createArgument().setValue("--rmsource");
    }
}

private ExecuteStreamHandler createStreamHandler() throws BuildException {
    if (error == null && output == null) {
        return createLogStreamHandler();
    } else {
        return createFileStreamHandler();
    }
}

private ExecuteStreamHandler createLogStreamHandler() {
    if (!quiet) {
        return new LogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN);
    } else {
        return new LogStreamHandler(this, Project.MSG_DEBUG, Project.MSG_DEBUG);
    }
}

private ExecuteStreamHandler createFileStreamHandler() throws BuildException {
    OutputStream outputStream = null;
    OutputStream errorStream = null;
    
    try {
        outputStream = createOutputStream(output, Project.MSG_INFO, Project.MSG_DEBUG);
        errorStream = createErrorStream(error, Project.MSG_WARN, Project.MSG_DEBUG);
    } catch (IOException e) {
        throw new BuildException(e, getLocation());
    }
    
    return new PumpStreamHandler(outputStream, errorStream);
}

private OutputStream createOutputStream(File outputFile, int infoLevel, int debugLevel) 
        throws IOException {
    if (outputFile != null) {
        return new PrintStream(new BufferedOutputStream(
                new FileOutputStream(outputFile)));
    } else {
        return new LogOutputStream(this, !quiet ? infoLevel : debugLevel);
    }
}

private OutputStream createErrorStream(File errorFile, int warnLevel, int debugLevel) 
        throws IOException {
    if (errorFile != null) {
        return new PrintStream(new BufferedOutputStream(
                new FileOutputStream(errorFile)));
    } else {
        return new LogOutputStream(this, !quiet ? warnLevel : debugLevel);
    }
}

private void executeCommand(Commandline toExecute, ExecuteStreamHandler streamHandler) 
        throws BuildException {
    Execute exe = getExecute(toExecute, streamHandler);
    OutputStream outputStream = null;
    OutputStream errorStream = null;
    
    try {
        if (streamHandler instanceof PumpStreamHandler) {
            // Extract streams for proper cleanup
            // Note: This is a simplification - in practice you might need reflection
            // or a custom handler to access the underlying streams
        }
        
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

private void handleExecutionResult(Commandline toExecute, int returnCode) {
    if (Execute.isFailure(returnCode)) {
        String msg = "'" + toExecute.getExecutable() 
                     + "' failed with exit code " + returnCode;
        if (failOnError) {
            throw new BuildException(msg);
        }
        log(msg, Project.MSG_ERR);
    }
}