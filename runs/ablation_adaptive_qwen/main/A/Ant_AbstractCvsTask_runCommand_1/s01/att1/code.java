protected void runCommand(Commandline toExecute) throws BuildException {
    Environment env = setupEnvironment();
    setupPassFile(env);
    setupCvsRsh(env);
    
    Execute exe = createExecuteInstance();
    prepareExecution(exe, env, toExecute);
    executeCommand(exe);
}

private Environment setupEnvironment() {
    Environment env = new Environment();
    
    if (port > 0) {
        addPortVariables(env);
    }
    
    return env;
}

private void addPortVariables(Environment env) {
    Environment.Variable var = new Environment.Variable();
    var.setKey("CVS_CLIENT_PORT");
    var.setValue(String.valueOf(port));
    env.addVariable(var);

    var = new Environment.Variable();
    var.setKey("CVS_PSERVER_PORT");
    var.setValue(String.valueOf(port));
    env.addVariable(var);
}

private void setupPassFile(Environment env) {
    initializePassFileIfNeeded();
    
    if (passFile != null) {
        handlePassFileConfiguration(env);
    }
}

private void initializePassFileIfNeeded() {
    if (passFile == null) {
        File defaultPassFile = new File(
            System.getProperty("cygwin.user.home",
                System.getProperty("user.home"))
            + File.separatorChar + ".cvspass");

        if (defaultPassFile.exists()) {
            this.setPassfile(defaultPassFile);
        }
    }
}

private void handlePassFileConfiguration(Environment env) {
    if (passFile.isFile() && passFile.canRead()) {
        Environment.Variable var = new Environment.Variable();
        var.setKey("CVS_PASSFILE");
        var.setValue(String.valueOf(passFile));
        env.addVariable(var);
        log("Using cvs passfile: " + String.valueOf(passFile), Project.MSG_VERBOSE);
    } else if (!passFile.canRead()) {
        log("cvs passfile: " + String.valueOf(passFile)
            + " ignored as it is not readable",
            Project.MSG_WARN);
    } else {
        log("cvs passfile: " + String.valueOf(passFile)
            + " ignored as it is not a file",
            Project.MSG_WARN);
    }
}

private void setupCvsRsh(Environment env) {
    if (cvsRsh != null) {
        Environment.Variable var = new Environment.Variable();
        var.setKey("CVS_RSH");
        var.setValue(String.valueOf(cvsRsh));
        env.addVariable(var);
    }
}

private Execute createExecuteInstance() {
    return new Execute(getExecuteStreamHandler(), null);
}

private void prepareExecution(Execute exe, Environment env, Commandline toExecute) {
    exe.setAntRun(getProject());
    
    if (dest == null) {
        dest = getProject().getBaseDir();
    }

    if (!dest.exists()) {
        dest.mkdirs();
    }

    exe.setWorkingDirectory(dest);
    exe.setCommandline(toExecute.getCommandline());
    exe.setEnvironment(env.getVariables());
}

private void executeCommand(Execute exe) {
    try {
        String actualCommandLine = executeToString(exe);
        log(actualCommandLine, Project.MSG_VERBOSE);
        
        int retCode = exe.execute();
        log("retCode=" + retCode, Project.MSG_DEBUG);

        handleExecutionResult(retCode, actualCommandLine);
    } catch (IOException e) {
        handleException(e);
    } catch (BuildException e) {
        handleBuildException(e);
    } catch (Exception e) {
        handleGenericException(e);
    }
}

private void handleExecutionResult(int retCode, String actualCommandLine) {
    if (failOnError && Execute.isFailure(retCode)) {
        throw new BuildException("cvs exited with error code "
                                 + retCode
                                 + StringUtils.LINE_SEP
                                 + "Command line was ["
                                 + actualCommandLine + "]",
                                 getLocation());
    }
}

private void handleException(IOException e) {
    if (failOnError) {
        throw new BuildException(e, getLocation());
    }
    log("Caught exception: " + e.getMessage(), Project.MSG_WARN);
}

private void handleBuildException(BuildException e) {
    if (failOnError) {
        throw(e);
    }
    Throwable t = e.getCause();
    if (t == null) {
        t = e;
    }
    log("Caught exception: " + t.getMessage(), Project.MSG_WARN);
}

private void handleGenericException(Exception e) {
    if (failOnError) {
        throw new BuildException(e, getLocation());
    }
    log("Caught exception: " + e.getMessage(), Project.MSG_WARN);
}