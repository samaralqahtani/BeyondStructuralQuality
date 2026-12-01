protected void runCommand(Commandline toExecute) throws BuildException {
    Environment env = setupEnvironment();
    Execute exe = createExecute(env, toExecute);
    
    try {
        String actualCommandLine = executeToString(exe);
        log(actualCommandLine, Project.MSG_VERBOSE);
        
        int retCode = exe.execute();
        log("retCode=" + retCode, Project.MSG_DEBUG);
        
        handleResult(retCode, actualCommandLine);
    } catch (IOException e) {
        handleException(e, "Caught exception: " + e.getMessage());
    } catch (BuildException e) {
        handleBuildException(e);
    } catch (Exception e) {
        handleException(e, "Caught exception: " + e.getMessage());
    }
}

private Environment setupEnvironment() {
    Environment env = new Environment();
    setupPortEnvironment(env);
    setupPassFileEnvironment(env);
    setupCvsRshEnvironment(env);
    return env;
}

private void setupPortEnvironment(Environment env) {
    if (port > 0) {
        Environment.Variable var = new Environment.Variable();
        var.setKey("CVS_CLIENT_PORT");
        var.setValue(String.valueOf(port));
        env.addVariable(var);

        var = new Environment.Variable();
        var.setKey("CVS_PSERVER_PORT");
        var.setValue(String.valueOf(port));
        env.addVariable(var);
    }
}

private void setupPassFileEnvironment(Environment env) {
    initializePassFileIfNecessary();
    
    if (passFile != null) {
        if (passFile.isFile() && passFile.canRead()) {
            Environment.Variable var = new Environment.Variable();
            var.setKey("CVS_PASSFILE");
            var.setValue(String.valueOf(passFile));
            env.addVariable(var);
            log("Using cvs passfile: " + String.valueOf(passFile), Project.MSG_VERBOSE);
        } else {
            logPassFileWarning();
        }
    }
}

private void initializePassFileIfNecessary() {
    if (passFile == null) {
        File defaultPassFile = new File(
            System.getProperty("cygwin.user.home", System.getProperty("user.home"))
            + File.separatorChar + ".cvspass");

        if (defaultPassFile.exists()) {
            this.setPassfile(defaultPassFile);
        }
    }
}

private void logPassFileWarning() {
    if (!passFile.canRead()) {
        log("cvs passfile: " + String.valueOf(passFile)
            + " ignored as it is not readable",
            Project.MSG_WARN);
    } else {
        log("cvs passfile: " + String.valueOf(passFile)
            + " ignored as it is not a file",
            Project.MSG_WARN);
    }
}

private void setupCvsRshEnvironment(Environment env) {
    if (cvsRsh != null) {
        Environment.Variable var = new Environment.Variable();
        var.setKey("CVS_RSH");
        var.setValue(String.valueOf(cvsRsh));
        env.addVariable(var);
    }
}

private Execute createExecute(Environment env, Commandline toExecute) {
    Execute exe = new Execute(getExecuteStreamHandler(), null);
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
    
    return exe;
}

private void handleResult(int retCode, String actualCommandLine) throws BuildException {
    if (failOnError && Execute.isFailure(retCode)) {
        throw new BuildException("cvs exited with error code "
                                 + retCode
                                 + StringUtils.LINE_SEP
                                 + "Command line was ["
                                 + actualCommandLine + "]",
                                 getLocation());
    }
}

private void handleException(Exception e, String message) throws BuildException {
    if (failOnError) {
        throw new BuildException(e, getLocation());
    }
    log(message, Project.MSG_WARN);
}

private void handleBuildException(BuildException e) throws BuildException {
    if (failOnError) {
        throw(e);
    }
    Throwable t = e.getCause();
    if (t == null) {
        t = e;
    }
    log("Caught exception: " + t.getMessage(), Project.MSG_WARN);
}