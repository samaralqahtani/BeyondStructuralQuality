private TestResultHolder executeAsForked(JUnitTest test,
                                         ExecuteWatchdog watchdog,
                                         File casesFile)
        throws BuildException {
    warnIfPermissionsIgnored();

    CommandlineJava cmd = cloneCommandline();
    addTestArguments(cmd, test, casesFile);
    addRunnerArguments(cmd, test);

    FormatterElement[] formatters = mergeFormatters(test);
    addFormatterArguments(cmd, test, formatters);

    File vmWatcher = createTempPropertiesFile("junitvmwatcher");
    File propsFile = createTempPropertiesFile("junit");

    addFileArgument(cmd, Constants.CRASHFILE, vmWatcher);
    addFileArgument(cmd, Constants.PROPSFILE, propsFile);
    writeProjectProperties(propsFile);

    Execute execute = createForkedExecute(cmd, watchdog);
    configureEnvironment(execute);

    log(cmd.describeCommand(), Project.MSG_VERBOSE);
    checkForkedPath(cmd);

    TestResultHolder result = new TestResultHolder();
    try {
        result.exitCode = execute.execute();
    } catch (IOException e) {
        throw new BuildException("Process fork failed.", e, getLocation());
    } finally {
        processForkedResult(result, test, casesFile, watchdog,
                            vmWatcher, formatters);
        deletePropertiesFile(propsFile);
    }

    return result;
}

private void warnIfPermissionsIgnored() {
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

private void addTestArguments(CommandlineJava cmd,
                              JUnitTest test,
                              File casesFile) {
    if (casesFile == null) {
        addArgument(cmd, test.getName());
        if (test.getMethods() != null) {
            addArgument(cmd,
                        Constants.METHOD_NAMES + test.getMethodsString());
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

private void addFormatterArguments(CommandlineJava cmd,
                                   JUnitTest test,
                                   FormatterElement[] formatters) {
    for (int i = 0; i < formatters.length; i++) {
        FormatterElement formatter = formatters[i];
        if (formatter.shouldUse(this)) {
            addArgument(cmd, createFormatterArgument(formatter, test));
        }
    }
}

private String createFormatterArgument(FormatterElement formatter,
                                       JUnitTest test) {
    StringBuffer argument = new StringBuffer(STRING_BUFFER_SIZE);
    argument.append(Constants.FORMATTER);
    argument.append(formatter.getClassname());

    File output = getOutput(formatter, test);
    if (output != null) {
        argument.append(',');
        argument.append(output);
    }

    return argument.toString();
}

private void addBooleanArgument(CommandlineJava cmd,
                                String prefix,
                                boolean value) {
    addArgument(cmd, prefix + String.valueOf(value));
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
        properties.store(output,
                         "Ant JUnitTask generated properties file");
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
        new JUnitLogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN),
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

private void processForkedResult(TestResultHolder result,
                                 JUnitTest test,
                                 File casesFile,
                                 ExecuteWatchdog watchdog,
                                 File vmWatcher,
                                 FormatterElement[] formatters) {
    String vmCrashString = readVmWatcher(vmWatcher);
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

private String readVmWatcher(File vmWatcher) {
    BufferedReader reader = null;
    try {
        if (!vmWatcher.exists()) {
            return "Monitor file (" + vmWatcher.getAbsolutePath()
                + ") missing, location not writable,"
                + " testcase not started or mixing ant versions?";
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

private void deletePropertiesFile(File propsFile) {
    if (!FILE_UTILS.tryHardToDelete(propsFile)) {
        throw new BuildException(
            "Could not delete temporary properties file '"
            + propsFile.getAbsolutePath() + "'.");
    }
}