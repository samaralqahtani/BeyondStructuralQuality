private TestResultHolder executeAsForked(JUnitTest test,
                                         ExecuteWatchdog watchdog,
                                         File casesFile)
        throws BuildException {

    warnIfPermissionsAreIgnored();

    CommandlineJava cmd = cloneCommandline();
    configureTestArguments(cmd, test, casesFile);
    configureExecutionArguments(cmd, test);

    FormatterElement[] formatters = configureFormatters(cmd, test);
    File vmWatcher = configureTemporaryFile(cmd, "junitvmwatcher",
            Constants.CRASHFILE);
    File propsFile = configureTemporaryFile(cmd, "junit",
            Constants.PROPSFILE);

    writeProjectProperties(propsFile);

    Execute execute = createExecute(cmd, watchdog);
    log(cmd.describeCommand(), Project.MSG_VERBOSE);
    checkForkedPath(cmd);

    return executeForkedProcess(
            execute, watchdog, test, casesFile, formatters,
            vmWatcher, propsFile);
}

private void warnIfPermissionsAreIgnored() {
    if (perm != null) {
        log("Permissions ignored when running in forked mode!",
                Project.MSG_WARN);
    }
}

private CommandlineJava cloneCommandline() {
    try {
        return (CommandlineJava) getCommandline().clone();
    } catch (CloneNotSupportedException e) {
        throw new BuildException("This shouldn't happen", e, getLocation());
    }
}

private void configureTestArguments(CommandlineJava cmd,
                                    JUnitTest test,
                                    File casesFile) {
    if (casesFile != null) {
        log("Running multiple tests in the same VM", Project.MSG_VERBOSE);
        addArgument(cmd, Constants.TESTSFILE + casesFile);
        return;
    }

    addArgument(cmd, test.getName());
    if (test.getMethods() != null) {
        addArgument(cmd, Constants.METHOD_NAMES + test.getMethodsString());
    }
}

private void configureExecutionArguments(CommandlineJava cmd,
                                         JUnitTest test) {
    addArgument(cmd, Constants.FILTERTRACE + test.getFiltertrace());
    addArgument(cmd, Constants.HALT_ON_ERROR + test.getHaltonerror());
    addArgument(cmd, Constants.HALT_ON_FAILURE + test.getHaltonfailure());

    checkIncludeAntRuntime(cmd);
    checkIncludeSummary(cmd);

    addArgument(cmd, Constants.SHOWOUTPUT + String.valueOf(showOutput));
    addArgument(cmd, Constants.OUTPUT_TO_FORMATTERS
            + String.valueOf(outputToFormatters));
    addArgument(cmd, Constants.LOG_FAILED_TESTS
            + String.valueOf(logFailedTests));
    addArgument(cmd, Constants.LOGTESTLISTENEREVENTS
            + String.valueOf(getEnableTestListenerEvents()));
}

private FormatterElement[] configureFormatters(CommandlineJava cmd,
                                                JUnitTest test) {
    FormatterElement[] formatters = mergeFormatters(test);

    for (int i = 0; i < formatters.length; i++) {
        FormatterElement formatter = formatters[i];
        if (formatter.shouldUse(this)) {
            addArgument(cmd, createFormatterArgument(formatter, test));
        }
    }

    return formatters;
}

private String createFormatterArgument(FormatterElement formatter,
                                       JUnitTest test) {
    StringBuffer argument = new StringBuffer(STRING_BUFFER_SIZE);
    argument.append(Constants.FORMATTER);
    argument.append(formatter.getClassname());

    File output = getOutput(formatter, test);
    if (output != null) {
        argument.append(",");
        argument.append(output);
    }

    return argument.toString();
}

private File configureTemporaryFile(CommandlineJava cmd,
                                    String prefix,
                                    String argumentPrefix) {
    File file = createTempPropertiesFile(prefix);
    addArgument(cmd, argumentPrefix + file.getAbsolutePath());
    return file;
}

private void addArgument(CommandlineJava cmd, String value) {
    cmd.createArgument().setValue(value);
}

private void writeProjectProperties(File propsFile) {
    Properties properties = copyProjectProperties();

    try {
        FileOutputStream output = new FileOutputStream(propsFile);
        try {
            properties.store(
                    output, "Ant JUnitTask generated properties file");
        } finally {
            output.close();
        }
    } catch (IOException e) {
        FILE_UTILS.tryHardToDelete(propsFile);
        throw new BuildException(
                "Error creating temporary properties file.",
                e,
                getLocation());
    }
}

private Properties copyProjectProperties() {
    Hashtable projectProperties = getProject().getProperties();
    Properties properties = new Properties();

    for (Enumeration keys = projectProperties.keys();
         keys.hasMoreElements();) {
        Object key = keys.nextElement();
        properties.put(key, projectProperties.get(key));
    }

    return properties;
}

private Execute createExecute(CommandlineJava cmd,
                              ExecuteWatchdog watchdog) {
    Execute execute = new Execute(
            new JUnitLogStreamHandler(
                    this,
                    Project.MSG_INFO,
                    Project.MSG_WARN),
            watchdog);

    execute.setCommandline(cmd.getCommandline());
    execute.setAntRun(getProject());

    if (dir != null) {
        execute.setWorkingDirectory(dir);
    }

    String[] environment = env.getVariables();
    logEnvironment(environment);

    execute.setNewenvironment(newEnvironment);
    execute.setEnvironment(environment);
    return execute;
}

private void logEnvironment(String[] environment) {
    if (environment == null) {
        return;
    }

    for (int i = 0; i < environment.length; i++) {
        log("Setting environment variable: " + environment[i],
                Project.MSG_VERBOSE);
    }
}

private TestResultHolder executeForkedProcess(
        Execute execute,
        ExecuteWatchdog watchdog,
        JUnitTest test,
        File casesFile,
        FormatterElement[] formatters,
        File vmWatcher,
        File propsFile) {

    TestResultHolder result = new TestResultHolder();

    try {
        result.exitCode = execute.execute();
    } catch (IOException e) {
        throw new BuildException("Process fork failed.", e, getLocation());
    } finally {
        String vmCrashMessage = readAndDeleteVmWatcher(vmWatcher);
        updateResultAfterExecution(
                result,
                watchdog,
                test,
                casesFile,
                formatters,
                vmCrashMessage);
        deletePropertiesFile(propsFile);
    }

    return result;
}

private String readAndDeleteVmWatcher(File vmWatcher) {
    BufferedReader reader = null;

    try {
        if (!vmWatcher.exists()) {
            return createMissingWatcherMessage(vmWatcher);
        }

        reader = new BufferedReader(new FileReader(vmWatcher));
        return reader.readLine();
    } catch (Exception e) {
        e.printStackTrace();
        return "unknown";
    } finally {
        FileUtils.close(reader);
        if (vmWatcher.exists()) {
            FILE_UTILS.tryHardToDelete(vmWatcher);
        }
    }
}

private String createMissingWatcherMessage(File vmWatcher) {
    return "Monitor file (" + vmWatcher.getAbsolutePath()
            + ") missing, location not writable,"
            + " testcase not started or mixing ant versions?";
}

private void updateResultAfterExecution(
        TestResultHolder result,
        ExecuteWatchdog watchdog,
        JUnitTest test,
        File casesFile,
        FormatterElement[] formatters,
        String vmCrashMessage) {

    boolean timedOut = watchdog != null && watchdog.killedProcess();
    boolean crashed = timedOut
            || !Constants.TERMINATED_SUCCESSFULLY.equals(vmCrashMessage);

    JUnitTest reportedTest = test;
    if (casesFile != null && crashed) {
        reportedTest = createDummyTestForBatchTest(test);
    }

    if (timedOut) {
        result.timedOut = true;
        logTimeout(formatters, reportedTest, vmCrashMessage);
    } else if (crashed) {
        result.crashed = true;
        logVmCrash(formatters, reportedTest, vmCrashMessage);
    }
}

private void deletePropertiesFile(File propsFile) {
    if (!FILE_UTILS.tryHardToDelete(propsFile)) {
        throw new BuildException(
                "Could not delete temporary properties file '"
                        + propsFile.getAbsolutePath() + "'.");
    }
}