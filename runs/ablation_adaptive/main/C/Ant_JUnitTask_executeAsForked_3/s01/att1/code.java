private TestResultHolder executeAsForked(JUnitTest test, ExecuteWatchdog watchdog, File casesFile) throws BuildException {
    checkPermissions();
    CommandlineJava cmd = cloneCommandline();
    configureCommandline(test, cmd, casesFile);
    File vmWatcher = createTempPropertiesFile("junitvmwatcher");
    File propsFile = createTempPropertiesFile("junit");
    createAndStoreProperties(propsFile);
    Execute execute = createExecute(cmd, watchdog, propsFile);
    return executeAndMonitorTest(test, execute, vmWatcher, casesFile);
}

private void checkPermissions() {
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

private void configureCommandline(JUnitTest test, CommandlineJava cmd, File casesFile) {
    configureBasicTestSettings(test, cmd, casesFile);
    configureAdvancedTestSettings(cmd);
    configureFormatters(test, cmd);
    cmd.createArgument().setValue(Constants.CRASHFILE + vmWatcher.getAbsolutePath());
    cmd.createArgument().setValue(Constants.PROPSFILE + propsFile.getAbsolutePath());
}

private void configureBasicTestSettings(JUnitTest test, CommandlineJava cmd, File casesFile) {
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

private void configureAdvancedTestSettings(CommandlineJava cmd) {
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
    StringBuffer formatterArg = new StringBuffer(STRING_BUFFER_SIZE);
    final FormatterElement[] feArray = mergeFormatters(test);
    for (FormatterElement fe : feArray) {
        if (fe.shouldUse(this)) {
            formatterArg.append(Constants.FORMATTER);
            formatterArg.append(fe.getClassname());
            File outFile = getOutput(fe, test);
            if (outFile != null) {
                formatterArg.append(",");
                formatterArg.append(outFile);
            }
            cmd.createArgument().setValue(formatterArg.toString());
            formatterArg = new StringBuffer();
        }
    }
}

private void createAndStoreProperties(File propsFile) throws BuildException {
    Hashtable p = getProject().getProperties();
    Properties props = new Properties();
    for (Enumeration e = p.keys(); e.hasMoreElements();) {
        Object key = e.nextElement();
        props.put(key, p.get(key));
    }
    try {
        FileOutputStream outstream = new FileOutputStream(propsFile);
        props.store(outstream, "Ant JUnitTask generated properties file");
        outstream.close();
    } catch (java.io.IOException e) {
        FILE_UTILS.tryHardToDelete(propsFile);
        throw new BuildException("Error creating temporary properties file.", e, getLocation());
    }
}

private Execute createExecute(CommandlineJava cmd, ExecuteWatchdog watchdog, File propsFile) {
    Execute execute = new Execute(new JUnitLogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN), watchdog);
    execute.setCommandline(cmd.getCommandline());
    execute.setAntRun(getProject());
    if (dir != null) {
        execute.setWorkingDirectory(dir);
    }
    setEnvironmentVariables(execute);
    log(cmd.describeCommand(), Project.MSG_VERBOSE);
    checkForkedPath(cmd);
    return execute;
}

private void setEnvironmentVariables(Execute execute) {
    String[] environment = env.getVariables();
    if (environment != null) {
        for (String envVar : environment) {
            log("Setting environment variable: " + envVar, Project.MSG_VERBOSE);
        }
    }
    execute.setNewenvironment(newEnvironment);
    execute.setEnvironment(environment);
}

private TestResultHolder executeAndMonitorTest(JUnitTest test, Execute execute, File vmWatcher, File casesFile) throws BuildException {
    TestResultHolder result = new TestResultHolder();
    try {
        result.exitCode = execute.execute();
    } catch (IOException e) {
        throw new BuildException("Process fork failed.", e, getLocation());
    } finally {
        String vmCrashString = getVmCrashString(vmWatcher);
        boolean crash = (watchdog != null && watchdog.killedProcess()) || !Constants.TERMINATED_SUCCESSFULLY.equals(vmCrashString);
        if (casesFile != null && crash) {
            test = createDummyTestForBatchTest(test);
        }
        if (watchdog != null && watchdog.killedProcess()) {
            result.timedOut = true;
            logTimeout(feArray, test, vmCrashString);
        } else if (crash) {
            result.crashed = true;
            logVmCrash(feArray, test, vmCrashString);
        }
        if (!FILE_UTILS.tryHardToDelete(propsFile)) {
            throw new BuildException("Could not delete temporary properties file '" + propsFile.getAbsolutePath() + "'.");
        }
    }
    return result;
}

private String getVmCrashString(File vmWatcher) {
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
        FileUtils.close(br);
        if (vmWatcher.exists()) {
            FILE_UTILS.tryHardToDelete(vmWatcher);
        }
    }
    return vmCrashString;
}