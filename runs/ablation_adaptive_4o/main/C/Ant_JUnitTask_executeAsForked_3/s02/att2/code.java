private TestResultHolder executeAsForked(JUnitTest test, ExecuteWatchdog watchdog, File casesFile) throws BuildException {
    validatePermissions();
    CommandlineJava cmd = cloneCommandline();
    configureTestArguments(test, casesFile, cmd);
    configureExecutionSettings(test, cmd);
    configureFormatters(test, cmd);
    File vmWatcher = createTempPropertiesFile("junitvmwatcher");
    File propsFile = createAndPopulatePropertiesFile();
    configureCrashAndPropsFiles(cmd, vmWatcher, propsFile);
    Execute execute = setupExecutionEnvironment(cmd, watchdog);
    logCommand(cmd);

    TestResultHolder result = executeTestProcess(execute, vmWatcher, propsFile, test, watchdog);
    cleanupTempFiles(vmWatcher, propsFile);
    return result;
}

private void validatePermissions() {
    if (perm != null) {
        log("Permissions ignored when running in forked mode!", Project.MSG_WARN);
    }
}

private CommandlineJava cloneCommandline() throws BuildException {
    try {
        return (CommandlineJava) getCommandline().clone();
    } catch (CloneNotSupportedException e) {
        throw new BuildException("This shouldn't happen", e, getLocation());
    }
}

private void configureTestArguments(JUnitTest test, File casesFile, CommandlineJava cmd) {
    if (casesFile == null) {
        cmd.createArgument().setValue(test.getName());
        if (test.getMethods() != null) {
            cmd.createArgument().setValue(Constants.METHOD_NAMES + test.getMethodsString());
        }
    } else {
        log("Running multiple tests in the same VM", Project.MSG_VERBOSE);
        cmd.createArgument().setValue(Constants.TESTSFILE + casesFile);
    }
}

private void configureExecutionSettings(JUnitTest test, CommandlineJava cmd) {
    cmd.createArgument().setValue(Constants.FILTERTRACE + test.getFiltertrace());
    cmd.createArgument().setValue(Constants.HALT_ON_ERROR + test.getHaltonerror());
    cmd.createArgument().setValue(Constants.HALT_ON_FAILURE + test.getHaltonfailure());
    checkIncludeAntRuntime(cmd);
    checkIncludeSummary(cmd);
    cmd.createArgument().setValue(Constants.SHOWOUTPUT + String.valueOf(showOutput));
    cmd.createArgument().setValue(Constants.OUTPUT_TO_FORMATTERS + String.valueOf(outputToFormatters));
    cmd.createArgument().setValue(Constants.LOG_FAILED_TESTS + String.valueOf(logFailedTests));
    cmd.createArgument().setValue(Constants.LOGTESTLISTENEREVENTS + String.valueOf(getEnableTestListenerEvents()));
}

private void configureFormatters(JUnitTest test, CommandlineJava cmd) {
    FormatterElement[] feArray = mergeFormatters(test);
    for (int i = 0; i < feArray.length; i++) {
        FormatterElement fe = feArray[i];
        if (fe.shouldUse(this)) {
            StringBuffer formatterArg = new StringBuffer(Constants.FORMATTER).append(fe.getClassname());
            File outFile = getOutput(fe, test);
            if (outFile != null) {
                formatterArg.append(",").append(outFile);
            }
            cmd.createArgument().setValue(formatterArg.toString());
        }
    }
}

private File createAndPopulatePropertiesFile() throws BuildException {
    File propsFile = createTempPropertiesFile("junit");
    Properties props = new Properties();
    Hashtable projectProps = getProject().getProperties();
    for (Enumeration e = projectProps.keys(); e.hasMoreElements();) {
        Object key = e.nextElement();
        props.put(key, projectProps.get(key));
    }
    FileOutputStream outstream = null;
    try {
        outstream = new FileOutputStream(propsFile);
        props.store(outstream, "Ant JUnitTask generated properties file");
    } catch (IOException e) {
        FILE_UTILS.tryHardToDelete(propsFile);
        throw new BuildException("Error creating temporary properties file.", e, getLocation());
    } finally {
        FileUtils.close(outstream);
    }
    return propsFile;
}

private void configureCrashAndPropsFiles(CommandlineJava cmd, File vmWatcher, File propsFile) {
    cmd.createArgument().setValue(Constants.CRASHFILE + vmWatcher.getAbsolutePath());
    cmd.createArgument().setValue(Constants.PROPSFILE + propsFile.getAbsolutePath());
}

private Execute setupExecutionEnvironment(CommandlineJava cmd, ExecuteWatchdog watchdog) {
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
    return execute;
}

private void logCommand(CommandlineJava cmd) {
    log(cmd.describeCommand(), Project.MSG_VERBOSE);
    checkForkedPath(cmd);
}

private TestResultHolder executeTestProcess(Execute execute, File vmWatcher, File propsFile, JUnitTest test, ExecuteWatchdog watchdog) throws BuildException {
    TestResultHolder result = new TestResultHolder();
    try {
        result.exitCode = execute.execute();
    } catch (IOException e) {
        throw new BuildException("Process fork failed.", e, getLocation());
    } finally {
        handleVmCrash(vmWatcher, test, watchdog, result);
    }
    return result;
}

private void handleVmCrash(File vmWatcher, JUnitTest test, ExecuteWatchdog watchdog, TestResultHolder result) {
    String vmCrashString = readVmCrashFile(vmWatcher);
    boolean crash = (watchdog != null && watchdog.killedProcess()) || !Constants.TERMINATED_SUCCESSFULLY.equals(vmCrashString);

    if (crash && test.getMethods() == null) {
        test = createDummyTestForBatchTest(test);
    }

    if (watchdog != null && watchdog.killedProcess()) {
        result.timedOut = true;
        logTimeout(mergeFormatters(test), test, vmCrashString);
    } else if (crash) {
        result.crashed = true;
        logVmCrash(mergeFormatters(test), test, vmCrashString);
    }
}

private String readVmCrashFile(File vmWatcher) {
    if (!vmWatcher.exists()) {
        return "Monitor file (" + vmWatcher.getAbsolutePath() + ") missing, location not writable, testcase not started or mixing ant versions?";
    }
    BufferedReader br = null;
    try {
        br = new BufferedReader(new FileReader(vmWatcher));
        return br.readLine();
    } catch (IOException e) {
        log("Error reading VM crash file: " + e.getMessage(), Project.MSG_WARN);
        return "unknown";
    } finally {
        FileUtils.close(br);
    }
}

private void cleanupTempFiles(File vmWatcher, File propsFile) throws BuildException {
    if (vmWatcher.exists()) {
        FILE_UTILS.tryHardToDelete(vmWatcher);
    }
    if (!FILE_UTILS.tryHardToDelete(propsFile)) {
        throw new BuildException("Could not delete temporary properties file '" + propsFile.getAbsolutePath() + "'.");
    }
}