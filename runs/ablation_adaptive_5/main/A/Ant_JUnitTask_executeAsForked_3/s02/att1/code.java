private TestResultHolder executeAsForked(JUnitTest test,
                                         ExecuteWatchdog watchdog,
                                         File casesFile)
        throws BuildException {

    warnAboutIgnoredPermissions();

    CommandlineJava cmd = cloneCommandline();
    addTestArguments(cmd, test, casesFile);
    addExecutionArguments(cmd, test);

    final FormatterElement[] formatters = addFormatterArguments(cmd, test);
    final File vmWatcher = createTempPropertiesFile("junitvmwatcher");
    final File propsFile = createTempPropertiesFile("junit");

    addFileArgument(cmd, Constants.CRASHFILE, vmWatcher);
    addFileArgument(cmd, Constants.PROPSFILE, propsFile);
    writeProjectProperties(propsFile);

    Execute execute = createExecute(watchdog, cmd);
    configureEnvironment(execute);

    log(cmd.describeCommand(), Project.MSG_VERBOSE);
    checkForkedPath(cmd);

    return executeForkedProcess(
        execute, watchdog, test, casesFile, formatters, vmWatcher, propsFile);
}

private void warnAboutIgnoredPermissions() {
    if (perm != null) {
        log("Permissions ignored when running in forked mode!", Project.MSG_WARN);
    }
}

private CommandlineJava cloneCommandline() {
    try {
        return (CommandlineJava) getCommandline().clone();
    } catch (CloneNotSupportedException e) {
        throw new BuildException("This shouldn't happen", e, getLocation());
    }
}

private void addTestArguments(CommandlineJava cmd,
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

private void addExecutionArguments(CommandlineJava cmd, JUnitTest test) {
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

private FormatterElement[] addFormatterArguments(CommandlineJava cmd,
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

private void addFileArgument(CommandlineJava cmd,
                             String prefix,
                             File file) {
    addArgument(cmd, prefix + file.getAbsolutePath());
}

private void addArgument(CommandlineJava cmd, String value) {
    cmd.createArgument().setValue(value);
}

private void writeProjectProperties(File propsFile) {
    Properties properties = new Properties();
    Hashtable projectProperties = getProject().getProperties();

    for (Enumeration keys = projectProperties.keys();
         keys.hasMoreElements();) {
        Object key = keys.nextElement();
        properties.put(key, projectProperties.get(key));
    }

    FileOutputStream output = null;
    try {
        output = new FileOutputStream(propsFile);
        properties.store(output, "Ant JUnitTask generated properties file");
    } catch (IOException e) {
        FILE_UTILS.tryHardToDelete(propsFile);
        throw new BuildException(
            "Error creating temporary properties file.", e, getLocation());
    } finally {
        FileUtils.close(output);
    }
}

private Execute createExecute(ExecuteWatchdog watchdog,
                              CommandlineJava cmd) {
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

    return execute;
}

private void configureEnvironment(Execute execute) {
    String[] environment = env.getVariables();

    if (environment != null) {
        for (int i = 0; i < environment.length; i++) {
            log("Setting environment variable: " + environment[i],
                Project.MSG_VERBOSE);
        }
    }

    execute.setNewenvironment(newEnvironment);
    execute.setEnvironment(environment);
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
        String vmCrashMessage = readVmWatcher(vmWatcher);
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

private String readVmWatcher(File vmWatcher) {
    if (!vmWatcher.exists()) {
        return "Monitor file (" + vmWatcher.getAbsolutePath()
            + ") missing, location not writable,"
            + " testcase not started or mixing ant versions?";
    }

    BufferedReader reader = null;
    try {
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