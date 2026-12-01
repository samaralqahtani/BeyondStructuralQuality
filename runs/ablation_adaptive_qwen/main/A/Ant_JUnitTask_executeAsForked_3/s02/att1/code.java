private TestResultHolder executeAsForked(JUnitTest test,
                                             ExecuteWatchdog watchdog,
                                             File casesFile)
        throws BuildException
{
    handlePermissionsWarning();
    
    CommandlineJava cmd = createCommandlineClone();
    configureTestArguments(cmd, test, casesFile);
    configureExecutionOptions(cmd, test);
    configureFormatters(cmd, test);
    
    File vmWatcher = setupTemporaryFiles(cmd);
    File propsFile = createPropertiesFile();
    
    Execute execute = createExecuteInstance(watchdog);
    configureExecuteEnvironment(execute, cmd);
    
    log(cmd.describeCommand(), Project.MSG_VERBOSE);
    checkForkedPath(cmd);

    TestResultHolder result = new TestResultHolder();
    try {
        result.exitCode = execute.execute();
    } catch (IOException e) {
        throw new BuildException("Process fork failed.", e, getLocation());
    } finally {
        handlePostExecutionCleanup(vmWatcher, propsFile, watchdog, test, result);
    }

    return result;
}

private void handlePermissionsWarning() {
    if (perm != null) {
        log("Permissions ignored when running in forked mode!", Project.MSG_WARN);
    }
}

private CommandlineJava createCommandlineClone() throws BuildException {
    try {
        return (CommandlineJava) (getCommandline().clone());
    } catch (CloneNotSupportedException e) {
        throw new BuildException("This shouldn't happen", e, getLocation());
    }
}

private void configureTestArguments(CommandlineJava cmd, JUnitTest test, File casesFile) {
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

private void configureExecutionOptions(CommandlineJava cmd, JUnitTest test) {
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

private void configureFormatters(CommandlineJava cmd, JUnitTest test) {
    StringBuffer formatterArg = new StringBuffer(STRING_BUFFER_SIZE);
    final FormatterElement[] feArray = mergeFormatters(test);
    for (int i = 0; i < feArray.length; i++) {
        FormatterElement fe = feArray[i];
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

private File setupTemporaryFiles(CommandlineJava cmd) {
    File vmWatcher = createTempPropertiesFile("junitvmwatcher");
    cmd.createArgument().setValue(Constants.CRASHFILE + vmWatcher.getAbsolutePath());
    return vmWatcher;
}

private File createPropertiesFile() throws BuildException {
    File propsFile = createTempPropertiesFile("junit");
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
    return propsFile;
}

private Execute createExecuteInstance(ExecuteWatchdog watchdog) {
    return new Execute(
        new JUnitLogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN),
        watchdog);
}

private void configureExecuteEnvironment(Execute execute, CommandlineJava cmd) {
    execute.setCommandline(cmd.getCommandline());
    execute.setAntRun(getProject());
    if (dir != null) {
        execute.setWorkingDirectory(dir);
    }
    
    String[] environment = env.getVariables();
    if (environment != null) {
        for (int i = 0; i < environment.length; i++) {
            log("Setting environment variable: " + environment[i], Project.MSG_VERBOSE);
        }
    }
    execute.setNewenvironment(newEnvironment);
    execute.setEnvironment(environment);
}

private void handlePostExecutionCleanup(File vmWatcher, File propsFile, 
                                       ExecuteWatchdog watchdog, JUnitTest test, 
                                       TestResultHolder result) throws BuildException {
    String vmCrashString = readVmCrashString(vmWatcher);
    
    boolean crash = (watchdog != null && watchdog.killedProcess())
        || !Constants.TERMINATED_SUCCESSFULLY.equals(vmCrashString);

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
        throw new BuildException("Could not delete temporary properties file '" 
                               + propsFile.getAbsolutePath() + "'.");
    }
}

private String readVmCrashString(File vmWatcher) {
    String vmCrashString = "unknown";
    BufferedReader br = null;
    try {
        if (vmWatcher.exists()) {
            br = new BufferedReader(new FileReader(vmWatcher));
            vmCrashString = br.readLine();
        } else {
            vmCrashString = "Monitor file (" + vmWatcher.getAbsolutePath() 
                          + ") missing, location not writable," 
                          + " testcase not started or mixing ant versions?";
        }
    } catch (Exception e) {
        e.printStackTrace();
        // ignored.
    } finally {
        FileUtils.close(br);
        if (vmWatcher.exists()) {
            FILE_UTILS.tryHardToDelete(vmWatcher);
        }
    }
    return vmCrashString;
}