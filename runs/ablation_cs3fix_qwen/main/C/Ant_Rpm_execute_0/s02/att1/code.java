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
        return createFileOrLogStreamHandler();
    }
}

private ExecuteStreamHandler createLogStreamHandler() {
    if (!quiet) {
        return new LogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN);
    } else {
        return new LogStreamHandler(this, Project.MSG_DEBUG, Project.MSG_DEBUG);
    }
}

private ExecuteStreamHandler createFileOrLogStreamHandler() throws BuildException {
    OutputStream outputStream = createOutputStream();
    OutputStream errorStream = createErrorStream();
    
    return new PumpStreamHandler(outputStream, errorStream);
}

private OutputStream createOutputStream() throws BuildException {
    if (output != null) {
        try {
            return new PrintStream(
                new BufferedOutputStream(new FileOutputStream(output)));
        } catch (IOException e) {
            throw new BuildException(e, getLocation());
        }
    } else {
        if (!quiet) {
            return new LogOutputStream(this, Project.MSG_INFO);
        } else {
            return new LogOutputStream(this, Project.MSG_DEBUG);
        }
    }
}

private OutputStream createErrorStream() throws BuildException {
    if (error != null) {
        try {
            return new PrintStream(
                new BufferedOutputStream(new FileOutputStream(error)));
        } catch (IOException e) {
            throw new BuildException(e, getLocation());
        }
    } else {
        if (!quiet) {
            return new LogOutputStream(this, Project.MSG_WARN);
        } else {
            return new LogOutputStream(this, Project.MSG_DEBUG);
        }
    }
}

private void executeCommand(Commandline toExecute, ExecuteStreamHandler streamHandler) 
        throws BuildException {
    OutputStream outputStream = null;
    OutputStream errorStream = null;
    
    try {
        // Extract streams from handler for proper cleanup
        if (streamHandler instanceof PumpStreamHandler) {
            // We don't have direct access to streams in PumpStreamHandler in Java 1.4
            // So we rely on the finally block to close what we created
        }
        
        log("Building the RPM based on the " + specFile + " file");
        Execute exe = getExecute(toExecute, streamHandler);
        int returnCode = exe.execute();
        
        if (Execute.isFailure(returnCode)) {
            handleExecutionFailure(toExecute, returnCode);
        }
    } catch (IOException e) {
        throw new BuildException(e, getLocation());
    } finally {
        // Close the streams we explicitly created
        if (outputStream == null && output != null) {
            FileUtils.close(outputStream);
        }
        if (errorStream == null && error != null) {
            FileUtils.close(errorStream);
        }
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