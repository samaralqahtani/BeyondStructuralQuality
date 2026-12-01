private TestResultHolder executeAsForked(JUnitTest test, ExecuteWatchdog watchdog, File casesFile) throws BuildException {
    validatePermissions();
    CommandlineJava cmd = cloneCommandline();
    configureCommandline(cmd, test, casesFile);
    configureEnvironment(cmd);

    File vmWatcher = createTempPropertiesFile("junitvmwatcher");
    File propsFile = createTempPropertiesFile("junit");
    writePropertiesToFile(propsFile);

    Execute execute = setupExecute(cmd, watchdog);
    TestResultHolder result = executeTest(execute, vmWatcher, propsFile, test, casesFile);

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

    cmd.createArgument().setValue(Constants.FILTERTRACE + test.getFiltertrace());
    cmd.createArgument().setValue(Constants.HALT_ON_ERROR + test.getHaltonerror());
    cmd.createArgument().setValue(Constants.HALT_ON_FAILURE + test.getHaltonfailure());
    checkIncludeAntRuntime(cmd);
    checkIncludeSummary(cmd);

    cmd.createArgument().setValue(Constants.SHOWOUTPUT + String.valueOf(showOutput));
    cmd.createArgument().setValue(Constants.OUTPUT_TO_FORMATTERS + String.valueOf(outputToFormatters));
    cmd.createArgument().setValue(Constants.LOG_FAILED_TESTS + String.valueOf(logFailedTests));
    cmd.createArgument().setValue(Constants.LOGTESTLISTENEREVENTS + String.valueOf(getEnableTestListenerEvents()));

    addFormattersToCommandline(cmd, test);
    cmd.createArgument().setValue(Constants.CRASHFILE + createTempPropertiesFile("junitvmwatcher").getAbsolutePath());
    cmd.createArgument().setValue(Constants.PROPSFILE + createTempPropertiesFile("junit").getAbsolutePath());
}

private void addFormattersToCommandline(CommandlineJava cmd, JUnitTest test) {
    StringBuffer formatterArg = new StringBuffer(STRING_BUFFER_SIZE);
    FormatterElement[] feArray = mergeFormatters(test);
    for (FormatterElement fe : feArray) {
        if (fe.shouldUse(this)) {
            formatterArg.append(Constants.FORMATTER).append(fe.getClassname());
            File outFile = getOutput(fe, test);
            if (outFile != null) {
                formatterArg.append(",").append(outFile);
            }
            cmd.createArgument().setValue(formatterArg.toString());
            formatterArg.setLength(0);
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
    cmd.setNewenvironment(newEnvironment);
    cmd.setEnvironment(environment);
}

private void writePropertiesToFile(File propsFile) throws BuildException {
    Hashtable p = getProject().getProperties();
    Properties props = new Properties();
    for (Enumeration e = p.keys(); e.hasMoreElements();) {
        Object key = e.nextElement();
        props.put(key, p.get(key));
    }
    try (FileOutputStream outstream = new FileOutputStream(propsFile)) {
        props.store(outstream, "Ant JUnitTask generated properties file");
    } catch (IOException e) {
        FILE_UTILS.tryHardToDelete(propsFile);
        throw new BuildException("Error creating temporary properties file.", e, getLocation());
    }
}

private Execute setupExecute(CommandlineJava cmd, ExecuteWatchdog watchdog) {
    Execute execute = new Execute(new JUnitLogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN), watchdog);
    execute.setCommandline(cmd.getCommandline());
    execute.setAntRun(getProject());
    if (dir != null) {
        execute.setWorkingDirectory(dir);
    }
    return execute;
}

private TestResultHolder executeTest(Execute execute, File vmWatcher, File propsFile, JUnitTest test, File casesFile) throws BuildException {
    TestResultHolder result = new TestResultHolder();
    try {
        result.exitCode = execute.execute();
    } catch (IOException e) {
        throw new BuildException("Process fork failed.", e, getLocation());
    } finally {
        handleVmWatcher(vmWatcher, test, casesFile, result);
    }
    return result;
}

private void handleVmWatcher(File vmWatcher, JUnitTest test, File casesFile, TestResultHolder result) {
    String vmCrashString = readVmWatcher(vmWatcher);
    boolean crash = isCrashDetected(vmWatcher, vmCrashString);

    if (casesFile != null && crash) {
        test = createDummyTestForBatchTest(test);
    }

    if (result.timedOut = (watchdog != null && watchdog.killedProcess())) {
        logTimeout(mergeFormatters(test), test, vmCrashString);
    } else if (result.crashed = crash) {
        logVmCrash(mergeFormatters(test), test, vmCrashString);
    }
}

private String readVmWatcher(File vmWatcher) {
    String vmCrashString = "unknown";
    try (BufferedReader br = new BufferedReader(new FileReader(vmWatcher))) {
        if (vmWatcher.exists()) {
            vmCrashString = br.readLine();
        } else {
            vmCrashString = "Monitor file (" + vmWatcher.getAbsolutePath() + ") missing, location not writable, testcase not started or mixing ant versions?";
        }
    } catch (Exception e) {
        e.printStackTrace(); // Ignored
    }
    return vmCrashString;
}

private boolean isCrashDetected(File vmWatcher, String vmCrashString) {
    return (watchdog != null && watchdog.killedProcess()) || !Constants.TERMINATED_SUCCESSFULLY.equals(vmCrashString);
}

private void cleanupTempFiles(File vmWatcher, File propsFile) throws BuildException {
    if (vmWatcher.exists()) {
        FILE_UTILS.tryHardToDelete(vmWatcher);
    }
    if (!FILE_UTILS.tryHardToDelete(propsFile)) {
        throw new BuildException("Could not delete temporary properties file '" + propsFile.getAbsolutePath() + "'.");
    }
}