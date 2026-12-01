protected void runCommand(Commandline toExecute) throws BuildException {
    Environment env = setupEnvironment();
    Execute exe = setupExecute(env, toExecute);
    executeCommand(exe);
}

private Environment setupEnvironment() {
    Environment env = new Environment();
    setupPort(env);
    setupPassFile(env);
    setupCvsRsh(env);
    return env;
}

private void setupPort(Environment env) {
    if (port > 0) {
        addEnvironmentVariable(env, "CVS_CLIENT_PORT", String.valueOf(port));
        addEnvironmentVariable(env, "CVS_PSERVER_PORT", String.valueOf(port));
    }
}

private void setupPassFile(Environment env) {
    if (passFile == null) {
        File defaultPassFile = new File(System.getProperty("cygwin.user.home", System.getProperty("user.home")) + File.separatorChar + ".cvspass");
        if (defaultPassFile.exists()) {
            this.setPassfile(defaultPassFile);
        }
    }

    if (passFile != null) {
        if (passFile.isFile() && passFile.canRead()) {
            addEnvironmentVariable(env, "CVS_PASSFILE", String.valueOf(passFile));
            log("Using cvs passfile: " + String.valueOf(passFile), Project.MSG_VERBOSE);
        } else {
            String message = passFile.canRead() ? " ignored as it is not a file" : " ignored as it is not readable";
            log("cvs passfile: " + String.valueOf(passFile) + message, Project.MSG_WARN);
        }
    }
}

private void setupCvsRsh(Environment env) {
    if (cvsRsh != null) {
        addEnvironmentVariable(env, "CVS_RSH", String.valueOf(cvsRsh));
    }
}

private void addEnvironmentVariable(Environment env, String key, String value) {
    Environment.Variable var = new Environment.Variable();
    var.setKey(key);
    var.setValue(value);
    env.addVariable(var);
}

private Execute setupExecute(Environment env, Commandline toExecute) {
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

private void executeCommand(Execute exe) throws BuildException {
    try {
        String actualCommandLine = executeToString(exe);
        log(actualCommandLine, Project.MSG_VERBOSE);
        int retCode = exe.execute();
        log("retCode=" + retCode, Project.MSG_DEBUG);

        if (failOnError && Execute.isFailure(retCode)) {
            throw new BuildException("cvs exited with error code " + retCode + StringUtils.LINE_SEP + "Command line was [" + actualCommandLine + "]", getLocation());
        }
    } catch (Exception e) {
        if (failOnError) {
            throw new BuildException(e, getLocation());
        }
        log("Caught exception: " + e.getMessage(), Project.MSG_WARN);
    }
}