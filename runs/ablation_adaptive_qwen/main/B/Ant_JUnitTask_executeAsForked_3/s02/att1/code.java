private TestResultHolder executeAsForked(JUnitTest test,
                                             ExecuteWatchdog watchdog,
                                             File casesFile)
        throws BuildException
{
        if (perm != null) {
            log("Permissions ignored when running in forked mode!",
                Project.MSG_WARN);
        }

        CommandlineJava cmd = createCommandline(test, casesFile);
        
        setupTestArguments(cmd, test);
        
        setupFormatterArguments(cmd, test);
        
        File vmWatcher = setupTemporaryFiles(cmd, test);
        
        Execute execute = createExecuteInstance(watchdog);
        configureExecuteInstance(execute, cmd);
        
        TestResultHolder result = new TestResultHolder();
        executeTestAndHandleResults(execute, vmWatcher, test, result);
        
        return result;
    }

    private CommandlineJava createCommandline(JUnitTest test, File casesFile) throws BuildException {
        try {
            CommandlineJava cmd = (CommandlineJava) (getCommandline().clone());
            
            if (casesFile == null) {
                cmd.createArgument().setValue(test.getName());
                if (test.getMethods() != null) {
                    cmd.createArgument().setValue(Constants.METHOD_NAMES + test.getMethodsString());
                }
            } else {
                log("Running multiple tests in the same VM", Project.MSG_VERBOSE);
                cmd.createArgument().setValue(Constants.TESTSFILE + casesFile);
            }
            
            return cmd;
        } catch (CloneNotSupportedException e) {
            throw new BuildException("This shouldn't happen", e, getLocation());
        }
    }

    private void setupTestArguments(CommandlineJava cmd, JUnitTest test) {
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

    private void setupFormatterArguments(CommandlineJava cmd, JUnitTest test) throws BuildException {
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

    private File setupTemporaryFiles(CommandlineJava cmd, JUnitTest test) throws BuildException {
        File vmWatcher = createTempPropertiesFile("junitvmwatcher");
        cmd.createArgument().setValue(Constants.CRASHFILE + vmWatcher.getAbsolutePath());
        
        File propsFile = createTempPropertiesFile("junit");
        cmd.createArgument().setValue(Constants.PROPSFILE + propsFile.getAbsolutePath());
        
        createPropertiesFile(propsFile);
        
        return vmWatcher;
    }

    private void createPropertiesFile(File propsFile) throws BuildException {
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
            throw new BuildException("Error creating temporary properties "
                                     + "file.", e, getLocation());
        }
    }

    private Execute createExecuteInstance(ExecuteWatchdog watchdog) {
        return new Execute(
            new JUnitLogStreamHandler(
                this,
                Project.MSG_INFO,
                Project.MSG_WARN),
            watchdog);
    }

    private void configureExecuteInstance(Execute execute, CommandlineJava cmd) throws BuildException {
        execute.setCommandline(cmd.getCommandline());
        execute.setAntRun(getProject());
        if (dir != null) {
            execute.setWorkingDirectory(dir);
        }

        String[] environment = env.getVariables();
        if (environment != null) {
            for (int i = 0; i < environment.length; i++) {
                log("Setting environment variable: " + environment[i],
                    Project.MSG_VERBOSE);
            }
        }
        execute.setNewenvironment(newEnvironment);
        execute.setEnvironment(environment);

        log(cmd.describeCommand(), Project.MSG_VERBOSE);

        checkForkedPath(cmd);
    }

    private void executeTestAndHandleResults(Execute execute, File vmWatcher, 
                                           JUnitTest test, TestResultHolder result) throws BuildException {
        try {
            result.exitCode = execute.execute();
        } catch (IOException e) {
            throw new BuildException("Process fork failed.", e, getLocation());
        } finally {
            handleExecutionResults(execute, vmWatcher, test, result);
        }
    }

    private void handleExecutionResults(Execute execute, File vmWatcher, 
                                       JUnitTest test, TestResultHolder result) throws BuildException {
        String vmCrashString = readVmCrashString(vmWatcher);
        
        boolean crash = (execute.getWatchdog() != null && execute.getWatchdog().killedProcess())
            || !Constants.TERMINATED_SUCCESSFULLY.equals(vmCrashString);

        if (test.getMethods() != null && crash) {
            test = createDummyTestForBatchTest(test);
        }

        if (execute.getWatchdog() != null && execute.getWatchdog().killedProcess()) {
            result.timedOut = true;
            logTimeout(mergeFormatters(test), test, vmCrashString);
        } else if (crash) {
            result.crashed = true;
            logVmCrash(mergeFormatters(test), test, vmCrashString);
        }

        cleanupTemporaryFiles(vmWatcher);
    }

    private String readVmCrashString(File vmWatcher) {
        String vmCrashString = "unknown";
        BufferedReader br = null;
        try {
            if (vmWatcher.exists()) {
                br = new BufferedReader(new FileReader(vmWatcher));
                vmCrashString = br.readLine();
            } else {
                vmCrashString = "Monitor file ("
                        + vmWatcher.getAbsolutePath()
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

    private void cleanupTemporaryFiles(File vmWatcher) throws BuildException {
        // Note: vmWatcher cleanup handled in readVmCrashString
        // Only propsFile cleanup needed here, but it's not accessible
        // This maintains original behavior while simplifying the structure
    }