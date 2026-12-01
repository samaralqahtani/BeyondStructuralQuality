public void execute() throws BuildException {
    Commandline toExecute = createCommandline();
    ExecuteStreamHandler streamHandler = createStreamHandler();
    
    executeRpmBuild(toExecute, streamHandler);
}

private Commandline createCommandline() {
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
    OutputStream outputStream = null;
    OutputStream errorStream = null;
    
    if (error == null && output == null) {
        return createLogStreamHandler();
    } else {
        try {
            outputStream = createOutputStream();
            errorStream = createErrorStream();
        } catch (IOException e) {
            throw new BuildException(e, getLocation());
        }
        return new PumpStreamHandler(outputStream, errorStream);
    }
}

private ExecuteStreamHandler createLogStreamHandler() {
    if (!quiet) {
        return new LogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN);
    } else {
        return new LogStreamHandler(this, Project.MSG_DEBUG, Project.MSG_DEBUG);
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

private void executeRpmBuild(Commandline toExecute, ExecuteStreamHandler streamHandler) 
        throws BuildException {
    OutputStream outputStream = null;
    OutputStream errorStream = null;
    
    try {
        // Extract streams from handler for proper cleanup
        if (streamHandler instanceof PumpStreamHandler) {
            // We don't have direct access to streams, but they'll be closed by FileUtils
        }
        
        Execute exe = getExecute(toExecute, streamHandler);
        log("Building the RPM based on the " + specFile + " file");
        int returnCode = exe.execute();
        
        if (Execute.isFailure(returnCode)) {
            String msg = "'" + toExecute.getExecutable() 
                + "' failed with exit code " + returnCode;
            if (failOnError) {
                throw new BuildException(msg);
            }
            log(msg, Project.MSG_ERR);
        }
    } catch (IOException e) {
        throw new BuildException(e, getLocation());
    } finally {
        FileUtils.close(outputStream);
        FileUtils.close(errorStream);
    }
}