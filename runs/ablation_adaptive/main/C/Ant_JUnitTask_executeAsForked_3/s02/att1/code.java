private TestResultHolder executeAsForked(JUnitTest test, ExecuteWatchdog watchdog, File casesFile) throws BuildException {
    checkPermissions();
    CommandlineJava cmd = cloneCommandline();
    setupCommandlineArguments(test, casesFile, cmd);
    File vmWatcher = createTempPropertiesFile("junitvmwatcher");
    File propsFile = createTempPropertiesFile("junit");
    setupPropertiesFile(cmd, propsFile);
    Execute execute = createExecute(cmd, vmWatcher, watchdog);
    TestResultHolder result = executeCommand(execute, test, casesFile, vmWatcher);
    cleanupTempFiles(propsFile, vmWatcher);
    return result;
}

private void checkPermissions() {
    if (perm != null) {
        log("Permissions ignored when running in forked mode!", Project.MSG_WARN);
    }
}

private CommandlineJava cloneCommandline() throws BuildException {
    try {
        return (CommandlineJava) (getCommandline().clone());
    } catch (CloneNotSupportedException e) {
        throw new BuildException("This shouldn't happen", e, getLocation());
    }
}

private void setupCommandlineArguments(JUnitTest test, File casesFile, CommandlineJava cmd) {
    // omitted for brevity
}

private File createTempPropertiesFile(String prefix) {
    // omitted for brevity
}

private void setupPropertiesFile(CommandlineJava cmd, File propsFile) {
    // omitted for brevity
}

private Execute createExecute(CommandlineJava cmd, File vmWatcher, ExecuteWatchdog watchdog) {
    // omitted for brevity
}

private TestResultHolder executeCommand(Execute execute, JUnitTest test, File casesFile, File vmWatcher) {
    // omitted for brevity
}

private void cleanupTempFiles(File propsFile, File vmWatcher) {
    if (!FILE_UTILS.tryHardToDelete(propsFile)) {
        throw new BuildException("Could not delete temporary properties file '" + propsFile.getAbsolutePath() + "'.");
    }
    if (vmWatcher.exists()) {
        FILE_UTILS.tryHardToDelete(vmWatcher);
    }
}