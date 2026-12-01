protected void runCommand(Commandline toExecute) throws BuildException {
    setupEnvironmentVariables();
    setupPassFile();

    Execute exe = createExecutor(toExecute);
    executeCommand(exe);
}

private void setupEnvironmentVariables() {
    if (port > 0) {
        addEnvironmentVariable("CVS_CLIENT_PORT", String.valueOf(port));
        addEnvironmentVariable("CVS_PSERVER_PORT", String.valueOf(port));
    }

    if (cvsRsh != null) {
        addEnvironmentVariable("CVS_RSH", String.valueOf(cvsRsh));
    }
}

private void setupPassFile() {
    if (passFile == null) {
        passFile = getDefaultPassFile();
    }

    if (passFile != null) {
        if (passFile.isFile() && passFile.canRead()) {
            addEnvironmentVariable("CVS_PASSFILE", String.valueOf(passFile));
            log("Using CVS passfile: " + passFile, Project.MSG_VERBOSE);
        } else {
            logInvalidPassFile();
        }
    }
}

private File getDefaultPassFile() {
    File defaultPassFile = new File(System.getProperty("cygwin.user.home", System.getProperty("user.home"))
            + File.separatorChar + ".cvspass");
    return defaultPassFile.exists() ? defaultPassFile : null;
}

private void logInvalidPassFile() {
    if (!passFile.canRead()) {
        log("CVS passfile: " + passFile + " ignored as it is not readable", Project.MSG_WARN);
    } else {
        log("CVS passfile: " + passFile + " ignored as it is not a file", Project.MSG_WARN);
    }
}

private void addEnvironmentVariable(String key, String value) {
    Environment.Variable var = new Environment.Variable();
    var.setKey(key);
    var.setValue(value);
    env.addVariable(var);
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
            throw new BuildException("CVS exited with error code " + retCode
                    + StringUtils.LINE_SEP + "Command line was [" + actualCommandLine + "]", getLocation());
        }
    } catch (IOException | BuildException e) {
        handleExecutionException(e);
    } catch (Exception e) {
        handleGenericException(e);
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