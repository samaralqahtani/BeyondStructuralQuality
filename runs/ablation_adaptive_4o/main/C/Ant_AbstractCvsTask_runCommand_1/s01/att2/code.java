protected void runCommand(Commandline toExecute) throws BuildException {
    setupEnvironmentVariables();
    setupPassFile();
    setupCvsRsh();

    Execute exe = createExecuteInstance(toExecute);

    try {
        executeCommand(exe);
    } catch (IOException e) {
        handleIOException(e);
    } catch (BuildException e) {
        handleBuildException(e);
    } catch (Exception e) {
        handleGenericException(e);
    }
}

private void setupEnvironmentVariables() {
    if (port > 0) {
        addEnvironmentVariable("CVS_CLIENT_PORT", String.valueOf(port));
        addEnvironmentVariable("CVS_PSERVER_PORT", String.valueOf(port));
    }
}

private void setupPassFile() {
    if (passFile == null) {
        passFile = getDefaultPassFile();
    }

    if (passFile != null) {
        if (passFile.isFile() && passFile.canRead()) {
            addEnvironmentVariable("CVS_PASSFILE", passFile.toString());
            log("Using cvs passfile: " + passFile, Project.MSG_VERBOSE);
        } else {
            logInvalidPassFile();
        }
    }
}

private File getDefaultPassFile() {
    File defaultPassFile = new File(
        System.getProperty("cygwin.user.home", System.getProperty("user.home"))
        + File.separatorChar + ".cvspass");

    return defaultPassFile.exists() ? defaultPassFile : null;
}

private void logInvalidPassFile() {
    if (!passFile.canRead()) {
        log("cvs passfile: " + passFile + " ignored as it is not readable", Project.MSG_WARN);
    } else {
        log("cvs passfile: " + passFile + " ignored as it is not a file", Project.MSG_WARN);
    }
}

private void setupCvsRsh() {
    if (cvsRsh != null) {
        addEnvironmentVariable("CVS_RSH", cvsRsh);
    }
}

private void addEnvironmentVariable(String key, String value) {
    Environment.Variable var = new Environment.Variable();
    var.setKey(key);
    var.setValue(value);
    getEnvironment().addVariable(var);
}

private Environment getEnvironment() {
    if (env == null) {
        env = new Environment();
    }
    return env;
}

private Execute createExecuteInstance(Commandline toExecute) {
    Execute exe = new Execute(getExecuteStreamHandler(), null);
    exe.setAntRun(getProject());
    setupWorkingDirectory();
    exe.setWorkingDirectory(dest);
    exe.setCommandline(toExecute.getCommandline());
    exe.setEnvironment(getEnvironment().getVariables());
    return exe;
}

private void setupWorkingDirectory() {
    if (dest == null) {
        dest = getProject().getBaseDir();
    }
    if (!dest.exists()) {
        dest.mkdirs();
    }
}

private void executeCommand(Execute exe) throws IOException, BuildException {
    String actualCommandLine = executeToString(exe);
    log(actualCommandLine, Project.MSG_VERBOSE);

    int retCode = exe.execute();
    log("retCode=" + retCode, Project.MSG_DEBUG);

    if (failOnError && Execute.isFailure(retCode)) {
        throw new BuildException("cvs exited with error code " + retCode
            + StringUtils.LINE_SEP + "Command line was [" + actualCommandLine + "]", getLocation());
    }
}

private void handleIOException(IOException e) throws BuildException {
    if (failOnError) {
        throw new BuildException(e, getLocation());
    }
    log("Caught IOException: " + e.getMessage(), Project.MSG_WARN);
}

private void handleBuildException(BuildException e) throws BuildException {
    if (failOnError) {
        throw e;
    }
    Throwable cause = e.getCause() != null ? e.getCause() : e;
    log("Caught BuildException: " + cause.getMessage(), Project.MSG_WARN);
}

private void handleGenericException(Exception e) throws BuildException {
    if (failOnError) {
        throw new BuildException(e, getLocation());
    }
    log("Caught Exception: " + e.getMessage(), Project.MSG_WARN);
}