private TestResultHolder executeAsForked(JUnitTest test,
                                         ExecuteWatchdog watchdog,
                                         File casesFile)
        throws BuildException {
    warnAboutIgnoredPermissions();

    CommandlineJava cmd = cloneCommandline();
    addTestArguments(cmd, test, casesFile);
    addRunnerArguments(cmd, test);

    FormatterElement[] formatterElements = addFormatterArguments(cmd, test);
    File vmWatcher = addTemporaryFileArgument(cmd, Constants.CRASHFILE,
                                              "junitvmwatcher");
    File propsFile = addTemporaryFileArgument(cmd, Constants.PROPSFILE,
                                              "junit");
    writeProjectProperties(propsFile);

    Execute execute = createForkedExecute(cmd, watchdog);
    log(cmd.describeCommand(), Project.MSG_VERBOSE);
    checkForkedPath(cmd);

    TestResultHolder result = new TestResultHolder();
    try {
        result.exitCode = execute.execute();
    } catch (IOException e) {
        throw new BuildException("Process fork failed.", e, getLocation());
    } finally {
        processForkedExecutionResult(result, test, casesFile, watchdog,
                                     formatterElements, vmWatcher);
        deletePropertiesFile(propsFile);
    }

    return result;
}

private void warnAboutIgnoredPermissions() {
    if (perm != null) {
        log("Permissions ignored when running in forked mode!",
            Project.MSG_WARN);
    }
}

private CommandlineJava cloneCommandline() throws BuildException {
    try {
        return (CommandlineJava) getCommandline().clone();
    } catch (CloneNotSupportedException e) {
        throw new BuildException("This shouldn't happen", e, getLocation());
    }
}

private void addTestArguments(CommandlineJava cmd,
                              JUnitTest test,
                              File casesFile) {
    if (casesFile == null) {
        addArgument(cmd, test.getName());
        if (test.getMethods() != null) {
            addArgument(cmd, Constants.METHOD_NAMES
                        + test.getMethodsString());
        }
    } else {
        log("Running multiple tests in the same VM", Project.MSG_VERBOSE);
        addArgument(cmd, Constants.TESTSFILE + casesFile);
    }
}

private void addRunnerArguments(CommandlineJava cmd, JUnitTest test) {
    addArgument(cmd, Constants.FILTERTRACE + test.getFiltertrace());
    addArgument(cmd, Constants.HALT_ON_ERROR + test.getHaltonerror());
    addArgument(cmd, Constants.HALT_ON_FAILURE + test.getHaltonfailure());

    checkIncludeAntRuntime(cmd);
    checkIncludeSummary(cmd);

    addBooleanArgument(cmd, Constants.SHOWOUTPUT, showOutput);
    addBooleanArgument(cmd, Constants.OUTPUT_TO_FORMATTERS,
                       outputToFormatters);
    addBooleanArgument(cmd, Constants.LOG_FAILED_TESTS, logFailedTests);
    addBooleanArgument(cmd, Constants.LOGTESTLISTENEREVENTS,
                       getEnableTestListenerEvents());
}

private void addArgument(CommandlineJava cmd, String value) {
    cmd.createArgument().setValue(value);
}

private void addBooleanArgument(CommandlineJava cmd,
                                String prefix,
                                boolean value) {
    addArgument(cmd, prefix + String.valueOf(value));
}

private FormatterElement[] addFormatterArguments(CommandlineJava cmd,
                                                  JUnitTest test) {
    FormatterElement[] formatterElements = mergeFormatters(test);
    for (int i = 0; i < formatterElements.length; i++) {
        FormatterElement formatter = formatterElements[i];
        if (formatter.shouldUse(this)) {
            addArgument(cmd, createFormatterArgument(formatter, test));
        }
    }
    return formatterElements;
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

private File addTemporaryFileArgument(CommandlineJava cmd,
                                      String prefix,
                                      String filePrefix) {
    File file = createTempPropertiesFile(filePrefix);
    addArgument(cmd, prefix + file.getAbsolutePath());
    return file;
}

private void writeProjectProperties(File propsFile) throws BuildException {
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
        properties.store(output,
                         "Ant JUnitTask generated properties file");
        output.close();
        output = null;
    } catch (IOException e) {
        FILE_UTILS.tryHardToDelete(propsFile);
        throw new BuildException("Error creating temporary properties file.",
                                 e, getLocation());
    } finally {
        FileUtils.close(output);
    }
}

private Execute createForkedExecute(CommandlineJava cmd,
                                    ExecuteWatchdog watchdog) {
    Execute execute = new Execute(
        new JUnitLogStreamHandler(this,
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

private void processForkedExecutionResult(
        TestResultHolder result,
        JUnitTest test,
        File casesFile,
        ExecuteWatchdog watchdog,
        FormatterElement[] formatterElements,
        File vmWatcher) {
    String vmCrashString = readVmCrashString(vmWatcher);
    boolean timedOut = watchdog != null && watchdog.killedProcess();
    boolean crashed = timedOut
        || !Constants.TERMINATED_SUCCESSFULLY.equals(vmCrashString);

    if (casesFile != null && crashed) {
        test = createDummyTestForBatchTest(test);
    }

    if (timedOut) {
        result.timedOut = true;
        logTimeout(formatterElements, test, vmCrashString);
    } else if (crashed) {
        result.crashed = true;
        logVmCrash(formatterElements, test, vmCrashString);
    }
}

private String readVmCrashString(File vmWatcher) {
    if (!vmWatcher.exists()) {
        return createMissingMonitorMessage(vmWatcher);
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
        FILE_UTILS.tryHardToDelete(vmWatcher);
    }
}

private String createMissingMonitorMessage(File vmWatcher) {
    return "Monitor file (" + vmWatcher.getAbsolutePath()
        + ") missing, location not writable,"
        + " testcase not started or mixing ant versions?";
}

private void deletePropertiesFile(File propsFile) throws BuildException {
    if (!FILE_UTILS.tryHardToDelete(propsFile)) {
        throw new BuildException(
            "Could not delete temporary properties file '"
            + propsFile.getAbsolutePath() + "'.");
    }
}