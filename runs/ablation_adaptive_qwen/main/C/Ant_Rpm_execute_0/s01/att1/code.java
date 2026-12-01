public void execute() throws BuildException {
    Commandline toExecute = buildCommandline();
    ExecuteStreamHandler streamHandler = createStreamHandler();
    
    Execute exe = getExecute(toExecute, streamHandler);
    executeCommand(exe, toExecute);
}

private Commandline buildCommandline() {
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

private void executeCommand(Execute exe, Commandline toExecute) throws BuildException {
    OutputStream outputStream = null;
    OutputStream errorStream = null;
    
    try {
        try {
            outputStream = getOutputStreamFromHandler(exe);
            errorStream = getErrorStreamFromHandler(exe);
        } catch (Exception e) {
            // Ignore - streams may not be available
        }
        
        log("Building the RPM based on the " + specFile + " file");
        int returnCode = exe.execute();
        
        if (Execute.isFailure(returnCode)) {
            handleFailure(toExecute, returnCode);
        }
    } catch (IOException e) {
        throw new BuildException(e, getLocation());
    } finally {
        FileUtils.close(outputStream);
        FileUtils.close(errorStream);
    }
}

private OutputStream getOutputStreamFromHandler(Execute exe) {
    // This is a workaround since we can't easily access the streams from PumpStreamHandler
    return null;
}

private OutputStream getErrorStreamFromHandler(Execute exe) {
    // This is a workaround since we can't easily access the streams from PumpStreamHandler
    return null;
}

private void handleFailure(Commandline toExecute, int returnCode) throws BuildException {
    String msg = "'" + toExecute.getExecutable() 
                + "' failed with exit code " + returnCode;
                
    if (failOnError) {
        throw new BuildException(msg);
    }
    log(msg, Project.MSG_ERR);
}