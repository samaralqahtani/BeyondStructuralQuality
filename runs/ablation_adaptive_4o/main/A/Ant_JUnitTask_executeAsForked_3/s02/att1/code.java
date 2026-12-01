private TestResultHolder executeAsForked(JUnitTest test, ExecuteWatchdog watchdog, File casesFile) throws BuildException {
    warnIfPermissionsIgnored();
    CommandlineJava cmd = cloneCommandline();
    configureCommandlineArguments(cmd, test, casesFile);
    configureEnvironment(cmd);
    File vmWatcher = createTempPropertiesFile("junitvmwatcher");
    File propsFile = createAndPopulatePropertiesFile();
    cmd.createArgument().setValue(Constants.CRASHFILE + vmWatcher.getAbsolutePath());
    cmd.createArgument().setValue(Constants.PROPSFILE + propsFile.getAbsolutePath());

    Execute execute = setupExecutionEnvironment(cmd, watchdog);
    logCommand(cmd);

    TestResultHolder result = executeTestProcess(execute, vmWatcher, propsFile, test, casesFile, watchdog);
    return result;
}

private void warnIfPermissionsIgnored() {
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

private void configureCommandlineArguments(CommandlineJava cmd, JUnitTest test, File casesFile) {
    if (casesFile == null) {
        cmd.createArgument().setValue(test.getName());
        if (test.getMethods() != null) {
            cmd.createArgument().setValue(Constants.METHOD_NAMES + test.getMethodsString());
        }
    } else {
        log("Running multiple tests in the same VM", Project.MSG_VERBOSE);
        cmd.createArgument().setValue(Constants.TESTSFILE + casesFile);
    }
    addCommonArguments(cmd, test);
    addFormatterArguments(cmd, test);
}

private void addCommonArguments(CommandlineJava cmd, JUnitTest test) {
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

private void addFormatterArguments(CommandlineJava cmd, JUnitTest test) {
    FormatterElement[] formatters = mergeFormatters(test);
    for (FormatterElement formatter : formatters) {
        if (formatter.shouldUse(this)) {
            StringBuilder formatterArg = new StringBuilder(Constants.FORMATTER).append(formatter.getClassname());
            File outFile = getOutput(formatter, test);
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
    getProject().getProperties().forEach((key, value) -> props.put(key, value));
    try (FileOutputStream outstream = new FileOutputStream(propsFile)) {
        props.store(outstream, "Ant JUnitTask generated properties file");
    } catch (IOException e) {
        FILE_UTILS.tryHardToDelete(propsFile);
        throw new BuildException("Error creating temporary properties file.", e, getLocation());
    }
    return propsFile;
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
        for (String envVar : environment) {
            log("Setting environment variable: " + envVar, Project.MSG_VERBOSE);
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

private TestResultHolder executeTestProcess(Execute execute, File vmWatcher, File propsFile, JUnitTest test, File casesFile, ExecuteWatchdog watchdog) throws BuildException {
    TestResultHolder result = new TestResultHolder();
    try {
        result.exitCode = execute.execute();
    } catch (IOException e) {
        throw new BuildException("Process fork failed.", e, getLocation());
    } finally {
        handleTestProcessCompletion(vmWatcher, propsFile, test, casesFile, watchdog, result);
    }
    return result;
}

private void handleTestProcessCompletion(File vmWatcher, File propsFile, JUnitTest test, File casesFile, ExecuteWatchdog watchdog, TestResultHolder result) {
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
    if (!vmWatcher.exists()) {
        return "Monitor file (" + vmWatcher.getAbsolutePath() + ") missing, location not writable, testcase not started or mixing ant versions?";
    }
    try (BufferedReader br = new BufferedReader(new FileReader(vmWatcher))) {
        return br.readLine();
    } catch (IOException e) {
        e.printStackTrace();
        return "unknown";
    } finally {
        FILE_UTILS.tryHardToDelete(vmWatcher);
    }
}

private boolean isProcessCrashed(ExecuteWatchdog watchdog, String vmCrashString) {
    return (watchdog != null && watchdog.killedProcess()) || !Constants.TERMINATED_SUCCESSFULLY.equals(vmCrashString);
}