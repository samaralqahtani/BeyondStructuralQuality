private TestResultHolder executeAsForked(JUnitTest test,
                                         ExecuteWatchdog watchdog,
                                         File casesFile)
        throws BuildException {
    warnIfPermissionsAreIgnored();

    CommandlineJava cmd = cloneCommandline();
    configureForkedCommand(cmd, test, casesFile);

    FormatterElement[] formatters = addFormatterArguments(cmd, test);
    File vmWatcher = createTempPropertiesFile("junitvmwatcher");
    File propsFile = createTempPropertiesFile("junit");

    addForkedArgument(cmd, Constants.CRASHFILE
                          + vmWatcher.getAbsolutePath());
    addForkedArgument(cmd, Constants.PROPSFILE
                          + propsFile.getAbsolutePath());
    writeProjectProperties(propsFile);

    Execute execute = createForkedExecute(cmd, watchdog);
    configureForkedEnvironment(execute);

    log(cmd.describeCommand(), Project.MSG_VERBOSE);
    checkForkedPath(cmd);

    TestResultHolder result = new TestResultHolder();
    try {
        result.exitCode = execute.execute();
    } catch (IOException e) {
        throw new BuildException("Process fork failed.", e, getLocation());
    } finally {
        processForkedExecutionResult(result, test, casesFile, watchdog,
                                     formatters, vmWatcher);
        deleteTemporaryPropertiesFile(propsFile);
    }

    return result;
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

private void configureForkedCommand(CommandlineJava cmd,
                                    JUnitTest test,
                                    File casesFile) {
    addTestSelectionArguments(cmd, test, casesFile);

    addForkedArgument(cmd, Constants.FILTERTRACE + test.getFiltertrace());
    addForkedArgument(cmd, Constants.HALT_ON_ERROR + test.getHaltonerror());
    addForkedArgument(cmd, Constants.HALT_ON_FAILURE
                          + test.getHaltonfailure());

    checkIncludeAntRuntime(cmd);
    checkIncludeSummary(cmd);

    addForkedArgument(cmd, Constants.SHOWOUTPUT
                          + String.valueOf(showOutput));
    addForkedArgument(cmd, Constants.OUTPUT_TO_FORMATTERS
                          + String.valueOf(outputToFormatters));
    addForkedArgument(cmd, Constants.LOG_FAILED_TESTS
                          + String.valueOf(logFailedTests));
    addForkedArgument(cmd, Constants.LOGTESTLISTENEREVENTS
                          + String.valueOf(
                              getEnableTestListenerEvents()));
}

private void addTestSelectionArguments(CommandlineJava cmd,
                                       JUnitTest test,
                                       File casesFile) {
    if (casesFile == null) {
        addForkedArgument(cmd, test.getName());
        if (test.getMethods() != null) {
            addForkedArgument(cmd, Constants.METHOD_NAMES
                                  + test.getMethodsString());
        }
    } else {
        log("Running multiple tests in the same VM",
            Project.MSG_VERBOSE);
        addForkedArgument(cmd, Constants.TESTSFILE + casesFile);
    }
}

private void addForkedArgument(CommandlineJava cmd, String value) {
    cmd.createArgument().setValue(value);
}

private FormatterElement[] addFormatterArguments(CommandlineJava cmd,
                                                  JUnitTest test) {
    FormatterElement[] formatterElements = mergeFormatters(test);

    for (int i = 0; i < formatterElements.length; i++) {
        FormatterElement formatter = formatterElements[i];
        if (formatter.shouldUse(this)) {
            addForkedArgument(cmd,
                              createFormatterArgument(formatter, test));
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

private void writeProjectProperties(File propsFile) {
    Hashtable projectProperties = getProject().getProperties();
    Properties properties = new Properties();

    for (Enumeration keys = projectProperties.keys();
         keys.hasMoreElements();) {
        Object key = keys.nextElement();
        properties.put(key, projectProperties.get(key));
    }

    try {
        FileOutputStream output = new FileOutputStream(propsFile);
        properties.store(output,
                         "Ant JUnitTask generated properties file");
        output.close();
    } catch (IOException e) {
        FILE_UTILS.tryHardToDelete(propsFile);
        throw new BuildException(
            "Error creating temporary properties file.",
            e,
            getLocation());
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

    return execute;
}

private void configureForkedEnvironment(Execute execute) {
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

private void processForkedExecutionResult(TestResultHolder result,
                                          JUnitTest test,
                                          File casesFile,
                                          ExecuteWatchdog watchdog,
                                          FormatterElement[] formatters,
                                          File vmWatcher) {
    String vmCrashString = readVmCrashStatus(vmWatcher);
    boolean timedOut = watchdog != null && watchdog.killedProcess();
    boolean crashed = timedOut
        || !Constants.TERMINATED_SUCCESSFULLY.equals(vmCrashString);

    if (casesFile != null && crashed) {
        test = createDummyTestForBatchTest(test);
    }

    if (timedOut) {
        result.timedOut = true;
        logTimeout(formatters, test, vmCrashString);
    } else if (crashed) {
        result.crashed = true;
        logVmCrash(formatters, test, vmCrashString);
    }
}

private String readVmCrashStatus(File vmWatcher) {
    String vmCrashString = "unknown";
    BufferedReader reader = null;

    try {
        if (vmWatcher.exists()) {
            reader = new BufferedReader(new FileReader(vmWatcher));
            vmCrashString = reader.readLine();
        } else {
            vmCrashString = "Monitor file ("
                + vmWatcher.getAbsolutePath()
                + ") missing, location not writable,"
                + " testcase not started or mixing ant versions?";
        }
    } catch (Exception e) {
        e.printStackTrace();
    } finally {
        FileUtils.close(reader);
        if (vmWatcher.exists()) {
            FILE_UTILS.tryHardToDelete(vmWatcher);
        }
    }

    return vmCrashString;
}

private void deleteTemporaryPropertiesFile(File propsFile) {
    if (!FILE_UTILS.tryHardToDelete(propsFile)) {
        throw new BuildException(
            "Could not delete temporary properties file '"
            + propsFile.getAbsolutePath() + "'.");
    }
}