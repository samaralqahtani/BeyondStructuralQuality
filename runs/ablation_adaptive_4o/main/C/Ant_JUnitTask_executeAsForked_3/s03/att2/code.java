private TestResultHolder executeAsForked(JUnitTest test, ExecuteWatchdog watchdog, File casesFile) throws BuildException {
    validatePermissions();
    CommandlineJava cmd = cloneCommandline();
    configureTestArguments(test, casesFile, cmd);
    configureExecutionEnvironment(cmd);
    configureFormatters(test, cmd);
    File vmWatcher = createTempPropertiesFile("junitvmwatcher");
    File propsFile = createAndPopulatePropertiesFile();
    cmd.createArgument().setValue(Constants.CRASHFILE + vmWatcher.getAbsolutePath());
    cmd.createArgument().setValue(Constants.PROPSFILE + propsFile.getAbsolutePath());

    Execute execute = setupExecution(cmd, watchdog);
    TestResultHolder result = executeTest(execute, vmWatcher, propsFile, test, casesFile);
    return result;
}

private void validatePermissions() {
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

private void configureExecutionEnvironment(CommandlineJava cmd) {
    String[] environment = env.getVariables();
    if (environment != null) {
        for (int i = 0; i < environment.length; i++) {
            log("Setting environment variable: " + environment[i], Project.MSG_VERBOSE);
        }
    }
    cmd.setNewenvironment(newEnvironment);
    cmd.setEnvironment(environment);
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
        if (outstream != null) {
            try {
                outstream.close();
            } catch (IOException ignored) {
            }
        }
    }
    return propsFile;
}

private Execute setupExecution(CommandlineJava cmd, ExecuteWatchdog watchdog) {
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
        handleTestExecutionResult(vmWatcher, propsFile, test, casesFile, result);
    }
    return result;
}

private void handleTestExecutionResult(File vmWatcher, File propsFile, JUnitTest test, File casesFile, TestResultHolder result) throws BuildException {
    String vmCrashString = readVmCrashString(vmWatcher);
    boolean crash = isCrashDetected(vmWatcher, vmCrashString);
    if (casesFile != null && crash) {
        test = createDummyTestForBatchTest(test);
    }
    handleCrashOrTimeout(vmWatcher, propsFile, test, result, crash, vmCrashString);
}

private String readVmCrashString(File vmWatcher) {
    String vmCrashString = "unknown";
    BufferedReader br = null;
    try {
        if (vmWatcher.exists()) {
            br = new BufferedReader(new FileReader(vmWatcher));
            vmCrashString = br.readLine();
        } else {
            vmCrashString = "Monitor file (" + vmWatcher.getAbsolutePath() + ") missing, location not writable, testcase not started or mixing ant versions?";
        }
    } catch (Exception e) {
        e.printStackTrace();
    } finally {
        if (br != null) {
            try {
                br.close();
            } catch (IOException ignored) {
            }
        }
    }
    return vmCrashString;
}

private boolean isCrashDetected(File vmWatcher, String vmCrashString) {
    return (watchdog != null && watchdog.killedProcess()) || !Constants.TERMINATED_SUCCESSFULLY.equals(vmCrashString);
}

private void handleCrashOrTimeout(File vmWatcher, File propsFile, JUnitTest test, TestResultHolder result, boolean crash, String vmCrashString) throws BuildException {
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
    if (vmWatcher.exists()) {
        FILE_UTILS.tryHardToDelete(vmWatcher);
    }
}