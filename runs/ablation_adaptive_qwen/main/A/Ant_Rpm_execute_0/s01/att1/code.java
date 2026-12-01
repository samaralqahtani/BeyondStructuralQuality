    public void execute() throws BuildException {
        Commandline toExecute = createCommandLine();
        ExecuteStreamHandler streamHandler = createStreamHandler();
        
        executeCommand(toExecute, streamHandler);
    }

    private Commandline createCommandLine() {
        Commandline toExecute = new Commandline();
        toExecute.setExecutable(getRpmBuildCommand());
        
        if (topDir != null) {
            toExecute.createArgument().setValue("--define");
            toExecute.createArgument().setValue("_topdir " + topDir);
        }

        toExecute.createArgument().setLine(command);

        addOptionalArguments(toExecute);
        toExecute.createArgument().setValue("SPECS/" + specFile);
        
        return toExecute;
    }

    private String getRpmBuildCommand() {
        return rpmBuildCommand == null ? guessRpmBuildCommand() : rpmBuildCommand;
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

    private ExecuteStreamHandler createStreamHandler() {
        if (error == null && output == null) {
            return createLogStreamHandler();
        } else {
            return createFileStreamHandler();
        }
    }

    private ExecuteStreamHandler createLogStreamHandler() {
        int outputLevel = quiet ? Project.MSG_DEBUG : Project.MSG_INFO;
        int errorLevel = quiet ? Project.MSG_DEBUG : Project.MSG_WARN;
        return new LogStreamHandler(this, outputLevel, errorLevel);
    }

    private ExecuteStreamHandler createFileStreamHandler() {
        OutputStream outputStream = null;
        OutputStream errorStream = null;
        
        try {
            outputStream = createOutputStream();
            errorStream = createErrorStream();
        } catch (IOException e) {
            throw new BuildException(e, getLocation());
        }
        
        return new PumpStreamHandler(outputStream, errorStream);
    }

    private OutputStream createOutputStream() throws IOException {
        if (output != null) {
            return new PrintStream(new BufferedOutputStream(new FileOutputStream(output)));
        } else {
            int level = quiet ? Project.MSG_DEBUG : Project.MSG_INFO;
            return new LogOutputStream(this, level);
        }
    }

    private OutputStream createErrorStream() throws IOException {
        if (error != null) {
            return new PrintStream(new BufferedOutputStream(new FileOutputStream(error)));
        } else {
            int level = quiet ? Project.MSG_DEBUG : Project.MSG_WARN;
            return new LogOutputStream(this, level);
        }
    }

    private void executeCommand(Commandline toExecute, ExecuteStreamHandler streamHandler) {
        Execute exe = getExecute(toExecute, streamHandler);
        OutputStream outputStream = null;
        OutputStream errorStream = null;
        
        try {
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
            String message = "'" + toExecute.getExecutable() 
                + "' failed with exit code " + returnCode;
            if (failOnError) {
                throw new BuildException(message);
            }
            log(message, Project.MSG_ERR);
        }
    }