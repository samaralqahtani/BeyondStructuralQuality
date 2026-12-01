    public void execute() throws BuildException {
        Commandline toExecute = buildCommandLine();
        ExecuteStreamHandler streamHandler = createStreamHandler();
        
        Execute exe = getExecute(toExecute, streamHandler);
        executeCommand(exe, toExecute);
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
            BufferedOutputStream bos = new BufferedOutputStream(
                new FileOutputStream(outputFile));
            return new PrintStream(bos);
        } else if (!quiet) {
            return new LogOutputStream(this, infoLevel);
        } else {
            return new LogOutputStream(this, debugLevel);
        }
    }
    
    private OutputStream createErrorStream(File errorFile, int warnLevel, int debugLevel) 
            throws IOException {
        if (errorFile != null) {
            BufferedOutputStream bos = new BufferedOutputStream(
                new FileOutputStream(errorFile));
            return new PrintStream(bos);
        } else if (!quiet) {
            return new LogOutputStream(this, warnLevel);
        } else {
            return new LogOutputStream(this, debugLevel);
        }
    }
    
    private void executeCommand(Execute exe, Commandline toExecute) throws BuildException {
        OutputStream outputStream = null;
        OutputStream errorStream = null;
        
        try {
            if (exe.getStreamHandler() instanceof PumpStreamHandler) {
                PumpStreamHandler handler = (PumpStreamHandler) exe.getStreamHandler();
                outputStream = handler.getOut();
                errorStream = handler.getErr();
            }
            
            log("Building the RPM based on the " + specFile + " file");
            int returncode = exe.execute();
            
            if (Execute.isFailure(returncode)) {
                handleExecutionFailure(toExecute, returncode);
            }
        } catch (IOException e) {
            throw new BuildException(e, getLocation());
        } finally {
            FileUtils.close(outputStream);
            FileUtils.close(errorStream);
        }
    }
    
    private void handleExecutionFailure(Commandline toExecute, int returncode) 
            throws BuildException {
        String msg = "'" + toExecute.getExecutable() 
            + "' failed with exit code " + returncode;
            
        if (failOnError) {
            throw new BuildException(msg);
        }
        log(msg, Project.MSG_ERR);
    }