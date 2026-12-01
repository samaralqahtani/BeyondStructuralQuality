protected void runCommand(Commandline toExecute) throws BuildException {
    setupEnvironmentVariables();
    setupPassFile();

    Execute exe = createExecutor(toExecute);

    try {
        executeCommand(exe);
    } catch (IOException | BuildException e) {
        handleExecutionException(e);
    } catch (Exception e) {
        handleGenericException(e);
    }
}

private void setupEnvironmentVariables() {
    Environment env = new Environment();

    if (port > 0) {
        addEnvironmentVariable(env, "CVS_CLIENT_PORT", String.valueOf(port));
        addEnvironmentVariable(env, "CVS_PSERVER_PORT", String.valueOf(port));
    }

    if (cvsRsh != null) {
        addEnvironmentVariable(env, "CVS_RSH", cvsRsh);
    }
}

private void setupPassFile() {
    if (passFile == null) {
        File defaultPassFile = new File(System.getProperty("cygwin.user.home",
                System.getProperty("user.home")) + File.separatorChar + ".cvspass");
        if (defaultPassFile.exists()) {
            setPassfile(defaultPassFile);
        }
    }

    if (passFile != null) {
        if (passFile.isFile() && passFile.canRead()) {
            addEnvironmentVariable(new Environment(), "CVS_PASSFILE", passFile.toString());
            log("Using cvs passfile: " + passFile, Project.MSG_VERBOSE);
        } else {
            logInvalidPassFile();
        }
    }
}

private void logInvalidPassFile() {
    if (!passFile.canRead()) {
        log("cvs passfile: " + passFile + " ignored as it is not readable", Project.MSG_WARN);
    } else {
        log("cvs passfile: " + passFile + " ignored as it is not a file", Project.MSG_WARN);
    }
}

private Execute createExecutor(Commandline toExecute) {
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
    exe.setEnvironment(new Environment().getVariables());
    return exe;
}

private void executeCommand(Execute exe) throws IOException, BuildException {
    String actualCommandLine = executeToString(exe);
    log(actualCommandLine, Project.MSG_VERBOSE);

    int retCode = exe.execute();
    log("retCode=" + retCode, Project.MSG_DEBUG);

    if (failOnError && Execute.isFailure(retCode)) {
        throw new BuildException("cvs exited with error code " + retCode
                + StringUtils.LINE_SEP + "Command line was [" + actualCommandLine + "]",
                getLocation());
    }
}

private void handleExecutionException(Exception e) throws BuildException {
    if (failOnError) {
        throw new BuildException(e, getLocation());
    }
    log("Caught exception: " + e.getMessage(), Project.MSG_WARN);
}

private void handleGenericException(Exception e) throws BuildException {
    if (failOnError) {
        throw new BuildException(e, getLocation());
    }
    log("Caught exception: " + e.getMessage(), Project.MSG_WARN);
}

private void addEnvironmentVariable(Environment env, String key, String value) {
    Environment.Variable var = new Environment.Variable();
    var.setKey(key);
    var.setValue(value);
    env.addVariable(var);
}