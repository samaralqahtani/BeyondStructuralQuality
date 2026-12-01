private TestResultHolder executeAsForked(JUnitTest test, ExecuteWatchdog watchdog, File casesFile) throws BuildException {
    if (perm != null) {
        log("Permissions ignored when running in forked mode!", Project.MSG_WARN);
    }

    CommandlineJava cmd = cloneCommandline();
    setupCommandlineArguments(test, casesFile, cmd);

    File vmWatcher = createTempPropertiesFile("junitvmwatcher");
    File propsFile = createTempPropertiesFile("junit");

    setupPropertiesFile(cmd, propsFile, getProject().getProperties());

    Execute execute = createExecute(cmd, watchdog);
    TestResultHolder result = executeCommand(execute, test, casesFile, vmWatcher);

    cleanupTempFiles(propsFile, vmWatcher);

    return result;
}

private CommandlineJava cloneCommandline() throws BuildException {
    try {
        return (CommandlineJava) (getCommandline().clone());
    } catch (CloneNotSupportedException e) {
        throw new BuildException("This shouldn't happen", e, getLocation());
    }
}

private void setupCommandlineArguments(JUnitTest test, File casesFile, CommandlineJava cmd) {
    // implementation details are not shown
}

private File createTempPropertiesFile(String prefix) {
    // implementation details are not shown
}

private void setupPropertiesFile(CommandlineJava cmd, File propsFile, Hashtable properties) throws BuildException {
    cmd.createArgument().setValue(Constants.PROPSFILE + propsFile.getAbsolutePath());
    Properties props = new Properties();
    for (Enumeration e = properties.keys(); e.hasMoreElements();) {
        Object key = e.nextElement();
        props.put(key, properties.get(key));
    }
    try (FileOutputStream outstream = new FileOutputStream(propsFile)) {
        props.store(outstream, "Ant JUnitTask generated properties file");
    } catch (java.io.IOException e) {
        FILE_UTILS.tryHardToDelete(propsFile);
        throw new BuildException("Error creating temporary properties file.", e, getLocation());
    }
}

private Execute createExecute(CommandlineJava cmd, ExecuteWatchdog watchdog) {
    Execute execute = new Execute(new JUnitLogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN), watchdog);
    execute.setCommandline(cmd.getCommandline());
    execute.setAntRun(getProject());
    if (dir != null) {
        execute.setWorkingDirectory(dir);
    }
    execute.setNewenvironment(newEnvironment);
    execute.setEnvironment(env.getVariables());
    log(cmd.describeCommand(), Project.MSG_VERBOSE);
    checkForkedPath(cmd);
    return execute;
}

private TestResultHolder executeCommand(Execute execute, JUnitTest test, File casesFile, File vmWatcher) throws BuildException {
    TestResultHolder result = new TestResultHolder();
    try {
        result.exitCode = execute.execute();
    } catch (IOException e) {
        throw new BuildException("Process fork failed.", e, getLocation());
    } finally {
        handleVmExit(result, test, casesFile, vmWatcher);
    }
    return result;
}

private void handleVmExit(TestResultHolder result, JUnitTest test, File casesFile, File vmWatcher) {
    // implementation details are not shown
}

private void cleanupTempFiles(File propsFile, File vmWatcher) {
    if (!FILE_UTILS.tryHardToDelete(propsFile)) {
        throw new BuildException("Could not delete temporary properties file '" + propsFile.getAbsolutePath() + "'.");
    }
    if (vmWatcher.exists()) {
        FILE_UTILS.tryHardToDelete(vmWatcher);
    }
}