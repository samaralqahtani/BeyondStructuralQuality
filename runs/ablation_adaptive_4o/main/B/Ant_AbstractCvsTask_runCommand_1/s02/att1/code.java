protected void runCommand(Commandline toExecute) throws BuildException {
    setupEnvironmentVariables();

    File workingDirectory = setupWorkingDirectory();

    Execute exe = createExecuteInstance(toExecute, workingDirectory);

    try {
        executeCommand(exe);
    } catch (IOException | BuildException | Exception e) {
        handleExecutionException(e);
    }
}

private void setupEnvironmentVariables() {
    Environment env = new Environment();

    setupPortEnvironmentVariables(env);
    setupPassFileEnvironmentVariable(env);
    setupCvsRshEnvironmentVariable(env);
}

private void setupPortEnvironmentVariables(Environment env) {
    if (port > 0) {
        addEnvironmentVariable(env, "CVS_CLIENT_PORT", String.valueOf(port));
        addEnvironmentVariable(env, "CVS_PSERVER_PORT", String.valueOf(port));
    }
}

private void setupPassFileEnvironmentVariable(Environment env) {
    if (passFile == null) {
        passFile = getDefaultPassFile();
    }

    if (passFile != null) {
        if (passFile.isFile() && passFile.canRead()) {
            addEnvironmentVariable(env, "CVS_PASSFILE", passFile.toString());
            log("Using cvs passfile: " + passFile, Project.MSG_VERBOSE);
        } else {
            logPassFileWarning();
        }
    }
}

private File getDefaultPassFile() {
    File defaultPassFile = new File(
        System.getProperty("cygwin.user.home", System.getProperty("user.home"))
        + File.separatorChar + ".cvspass");

    return defaultPassFile.exists() ? defaultPassFile : null;
}

private void logPassFileWarning() {
    if (!passFile.canRead()) {
        log("cvs passfile: " + passFile + " ignored as it is not readable", Project.MSG_WARN);
    } else {
        log("cvs passfile: " + passFile + " ignored as it is not a file", Project.MSG_WARN);
    }
}

private void setupCvsRshEnvironmentVariable(Environment env) {
    if (cvsRsh != null) {
        addEnvironmentVariable(env, "CVS_RSH", cvsRsh);
    }
}

private void addEnvironmentVariable(Environment env, String key, String value) {
    Environment.Variable var = new Environment.Variable();
    var.setKey(key);
    var.setValue(value);
    env.addVariable(var);
}

private File setupWorkingDirectory() {
    if (dest == null) {
        dest = getProject().getBaseDir();
    }

    if (!dest.exists()) {
        dest.mkdirs();
    }

    return dest;
}

private Execute createExecuteInstance(Commandline toExecute, File workingDirectory) {
    Execute exe = new Execute(getExecuteStreamHandler(), null);
    exe.setAntRun(getProject());
    exe.setWorkingDirectory(workingDirectory);
    exe.setCommandline(toExecute.getCommandline());
    exe.setEnvironment(new Environment().getVariables());
    return exe;
}

private void executeCommand(Execute exe) throws IOException {
    String actualCommandLine = executeToString(exe);
    log(actualCommandLine, Project.MSG_VERBOSE);

    int retCode = exe.execute();
    log("retCode=" + retCode, Project.MSG_DEBUG);

    if (failOnError && Execute.isFailure(retCode)) {
        throw new BuildException("cvs exited with error code " + retCode
            + StringUtils.LINE_SEP + "Command line was [" + actualCommandLine + "]", getLocation());
    }
}

private void handleExecutionException(Exception e) throws BuildException {
    if (failOnError) {
        if (e instanceof BuildException) {
            throw (BuildException) e;
        }
        throw new BuildException(e, getLocation());
    }

    log("Caught exception: " + e.getMessage(), Project.MSG_WARN);
}