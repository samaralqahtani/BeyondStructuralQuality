protected void runCommand(Commandline toExecute) throws BuildException {
    Environment env = setupEnvironment();
    Execute exe = setupExecute(env, toExecute);

    try {
        String actualCommandLine = executeToString(exe);
        log(actualCommandLine, Project.MSG_VERBOSE);
        int retCode = exe.execute();
        log("retCode=" + retCode, Project.MSG_DEBUG);
        handleExecuteError(retCode, actualCommandLine);
    } catch (IOException | BuildException | Exception e) {
        handleException(e);
    }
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
        env.addVariable(createEnvironmentVariable("CVS_CLIENT_PORT", String.valueOf(port)));
        env.addVariable(createEnvironmentVariable("CVS_PSERVER_PORT", String.valueOf(port)));
    }
}

private Environment.Variable createEnvironmentVariable(String key, String value) {
    Environment.Variable var = new Environment.Variable();
    var.setKey(key);
    var.setValue(value);
    return var;
}

private void setupPassFile(Environment env) {
    if (passFile == null) {
        File defaultPassFile = new File(System.getProperty("cygwin.user.home", System.getProperty("user.home")) + File.separatorChar + ".cvspass");
        if (defaultPassFile.exists()) {
            this.setPassfile(defaultPassFile);
        }
    }

    if (passFile != null) {
        handlePassFile(env);
    }
}

private void handlePassFile(Environment env) {
    if (passFile.isFile() && passFile.canRead()) {
        env.addVariable(createEnvironmentVariable("CVS_PASSFILE", String.valueOf(passFile)));
        log("Using cvs passfile: " + String.valueOf(passFile), Project.MSG_VERBOSE);
    } else {
        String message = passFile.canRead() ? "ignored as it is not a file" : "ignored as it is not readable";
        log("cvs passfile: " + String.valueOf(passFile) + " " + message, Project.MSG_WARN);
    }
}

private void setupCvsRsh(Environment env) {
    if (cvsRsh != null) {
        env.addVariable(createEnvironmentVariable("CVS_RSH", String.valueOf(cvsRsh)));
    }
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

private void handleExecuteError(int retCode, String actualCommandLine) throws BuildException {
    if (failOnError && Execute.isFailure(retCode)) {
        throw new BuildException("cvs exited with error code "
                + retCode
                + StringUtils.LINE_SEP
                + "Command line was ["
                + actualCommandLine + "]",
                getLocation());
    }
}

private void handleException(Exception e) throws BuildException {
    if (failOnError) {
        throw new BuildException(e, getLocation());
    }
    Throwable t = e instanceof BuildException ? e.getCause() : e;
    if (t == null) {
        t = e;
    }
    log("Caught exception: " + t.getMessage(), Project.MSG_WARN);
}