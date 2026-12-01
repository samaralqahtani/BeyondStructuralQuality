private TestResultHolder executeAsForked(JUnitTest test, ExecuteWatchdog watchdog, File casesFile) throws BuildException {
    if (perm != null) {
        log("Permissions ignored when running in forked mode!", Project.MSG_WARN);
    }

    CommandlineJava cmd;
    try {
        cmd = (CommandlineJava) (getCommandline().clone());
    } catch (CloneNotSupportedException e) {
        throw new BuildException("This shouldn't happen", e, getLocation());
    }
    configureCommandline(test, cmd, casesFile);

    File vmWatcher = createTempPropertiesFile("junitvmwatcher");
    cmd.createArgument().setValue(Constants.CRASHFILE + vmWatcher.getAbsolutePath());
    File propsFile = createTempPropertiesFile("junit");
    cmd.createArgument().setValue(Constants.PROPSFILE + propsFile.getAbsolutePath());
    createAndStoreProperties(propsFile);

    Execute execute = createExecute(cmd, watchdog);
    return executeAndMonitorTest(test, execute, vmWatcher, casesFile);
}

private void configureCommandline(JUnitTest test, CommandlineJava cmd, File casesFile) {
    // ... same as before ...
}

private void createAndStoreProperties(File propsFile) throws BuildException {
    // ... same as before ...
}

private Execute createExecute(CommandlineJava cmd, ExecuteWatchdog watchdog) {
    Execute execute = new Execute(new JUnitLogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN), watchdog);
    execute.setCommandline(cmd.getCommandline());
    execute.setAntRun(getProject());
    if (dir != null) {
        execute.setWorkingDirectory(dir);
    }

    String[] environment = env.getVariables();
    if (environment != null) {
        for (int i = 0; i < environment.length; i++) {
            log("Setting environment variable: " + environment[i], Project.MSG_VERBOSE);
        }
    }
    execute.setNewenvironment(newEnvironment);
    execute.setEnvironment(environment);

    log(cmd.describeCommand(), Project.MSG_VERBOSE);

    checkForkedPath(cmd);

    return execute;
}

private TestResultHolder executeAndMonitorTest(JUnitTest test, Execute execute, File vmWatcher, File casesFile) throws BuildException {
    // ... same as before ...
}