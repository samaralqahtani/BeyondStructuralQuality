private TestResultHolder executeAsForked(JUnitTest test, ExecuteWatchdog watchdog, File casesFile) throws BuildException {
    validatePermissions();
    CommandlineJava cmd = cloneCommandline();
    configureCommandline(cmd, test, casesFile);
    configureEnvironment(cmd);
    File vmWatcher = createTempPropertiesFile("junitvmwatcher");
    File propsFile = createTempPropertiesFile("junit");
    writePropertiesToFile(propsFile);
    Execute execute = setupExecution(cmd, watchdog);
    logCommand(cmd);
    checkForkedPath(cmd);
    return executeTestProcess(execute, vmWatcher, propsFile, test, casesFile, watchdog);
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

private void configureCommandline(CommandlineJava cmd, JUnitTest test, File casesFile) {
    if (casesFile == null) {
        cmd.createArgument().setValue(test.getName());
        if (test.getMethods() != null) {
            cmd.createArgument().setValue(Constants.METHOD_NAMES + test.getMethodsString());
        }
    } else {
        log("Running multiple tests in the same VM", Project.MSG_VERBOSE);
        cmd.createArgument().setValue(Constants.TESTSFILE + casesFile);
    }
    addTestOptions(cmd, test);
    addFormatters(cmd, test);
    cmd.createArgument().setValue(Constants.CRASHFILE + createTempPropertiesFile("junitvmwatcher").getAbsolutePath());
    cmd.createArgument().setValue(Constants.PROPSFILE + createTempPropertiesFile("junit").getAbsolutePath());
}

private void addTestOptions(CommandlineJava cmd, JUnitTest test) {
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

private void addFormatters(CommandlineJava cmd, JUnitTest test) {
    FormatterElement[] feArray = mergeFormatters(test);
    for (FormatterElement fe : feArray) {
        if (fe.shouldUse(this)) {
            StringBuilder formatterArg = new StringBuilder(Constants.FORMATTER).append(fe.getClassname());
            File outFile = getOutput(fe, test);
            if (outFile != null) {
                formatterArg.append(",").append(outFile);
            }
            cmd.createArgument().setValue(formatterArg.toString());
        }
    }
}

private void configureEnvironment(CommandlineJava cmd) {
    String[] environment = env.getVariables();
    if (environment != null) {
        for (String envVar : environment) {
            log("Setting environment variable: " + envVar, Project.MSG_VERBOSE);
        }
    }
}

private void writePropertiesToFile(File propsFile) throws BuildException {
    Properties props = new Properties();
    Hashtable projectProps = getProject().getProperties();
    for (Enumeration e = projectProps.keys(); e.hasMoreElements();) {
        Object key = e.nextElement();
        props.put(key, projectProps.get(key));
    }
    try (FileOutputStream outstream = new FileOutputStream(propsFile)) {
        props.store(outstream, "Ant JUnitTask generated properties file");
    } catch (IOException e) {
        FILE_UTILS.tryHardToDelete(propsFile);
        throw new BuildException("Error creating temporary properties file.", e, getLocation());
    }
}

private Execute setupExecution(CommandlineJava cmd, ExecuteWatchdog watchdog) {
    Execute execute = new Execute(new JUnitLogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN), watchdog);
    execute.setCommandline(cmd.getCommandline());
    execute.setAntRun(getProject());
    if (dir != null) {
        execute.setWorkingDirectory(dir);
    }
    execute.setNewenvironment(newEnvironment);
    execute.setEnvironment(env.getVariables());
    return execute;
}

private void logCommand(CommandlineJava cmd) {
    log(cmd.describeCommand(), Project.MSG_VERBOSE);
}

private TestResultHolder executeTestProcess(Execute execute, File vmWatcher, File propsFile, JUnitTest test, File casesFile, ExecuteWatchdog watchdog) throws BuildException {
    TestResultHolder result = new TestResultHolder();
    try {
        result.exitCode = execute.execute();
    } catch (IOException e) {
        throw new BuildException("Process fork failed.", e, getLocation());
    } finally {
        handleProcessCompletion(vmWatcher, propsFile, test, casesFile, watchdog, result);
    }
    return result;
}

private void handleProcessCompletion(File vmWatcher, File propsFile, JUnitTest test, File casesFile, ExecuteWatchdog watchdog, TestResultHolder result) {
    String vmCrashString = readVmCrashString(vmWatcher);
    boolean crash = isProcessCrashed(watchdog, vmCrashString);

    if (casesFile != null && crash) {
        test = createDummyTestForBatchTest(test);
    }

    if (watchdog != null && watchdog.killedProcess()) {
        result.timedOut = true;
        logTimeout(mergeFormatters(test), test, vmCrashString);
    } else if (crash) {
        result.crashed = true;
        logVmCrash(mergeFormatters(test), test, vmCrashString);
    }

    if (!FILE_UTILS.tryHardToDelete(propsFile)) {
        throw new BuildException("Could not delete temporary properties file '" + propsFile.getAbsolutePath() + "'.");
    }
}

private String readVmCrashString(File vmWatcher) {
    String vmCrashString = "unknown";
    try (BufferedReader br = new BufferedReader(new FileReader(vmWatcher))) {
        if (vmWatcher.exists()) {
            vmCrashString = br.readLine();
        } else {
            vmCrashString = "Monitor file (" + vmWatcher.getAbsolutePath() + ") missing, location not writable, testcase not started or mixing ant versions?";
        }
    } catch (Exception e) {
        e.printStackTrace();
    } finally {
        if (vmWatcher.exists()) {
            FILE_UTILS.tryHardToDelete(vmWatcher);
        }
    }
    return vmCrashString;
}

private boolean isProcessCrashed(ExecuteWatchdog watchdog, String vmCrashString) {
    return (watchdog != null && watchdog.killedProcess()) || !Constants.TERMINATED_SUCCESSFULLY.equals(vmCrashString);
}