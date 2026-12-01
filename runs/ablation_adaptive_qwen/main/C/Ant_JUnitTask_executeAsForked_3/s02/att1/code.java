private TestResultHolder executeAsForked(JUnitTest test,
                                             ExecuteWatchdog watchdog,
                                             File casesFile)
        throws BuildException
{
        if (perm != null) {
            log("Permissions ignored when running in forked mode!",
                Project.MSG_WARN);
        }

        CommandlineJava cmd = createCommandLine(test, casesFile);
        
        setupTestArguments(cmd, test);
        
        checkIncludeAntRuntime(cmd);
        checkIncludeSummary(cmd);
        setupJUnitArguments(cmd, test);
        
        FormatterElement[] feArray = mergeFormatters(test);
        setupFormatterArguments(cmd, feArray, test);
        
        File vmWatcher = createTempPropertiesFile("junitvmwatcher");
        File propsFile = createTempPropertiesFile("junit");
        cmd.createArgument().setValue(Constants.CRASHFILE + vmWatcher.getAbsolutePath());
        cmd.createArgument().setValue(Constants.PROPSFILE + propsFile.getAbsolutePath());
        
        Properties props = createPropertiesFromProject();
        writePropertiesToFile(props, propsFile);
        
        Execute execute = createExecuteInstance(watchdog);
        configureExecute(execute, cmd, vmWatcher);
        
        TestResultHolder result = new TestResultHolder();
        try {
            result.exitCode = execute.execute();
        } catch (IOException e) {
            throw new BuildException("Process fork failed.", e, getLocation());
        } finally {
            handleProcessCompletion(vmWatcher, propsFile, watchdog, feArray, test, result);
        }

        return result;
    }

    private CommandlineJava createCommandLine(JUnitTest test, File casesFile) throws BuildException {
        CommandlineJava cmd;
        try {
            cmd = (CommandlineJava) (getCommandline().clone());
        } catch (CloneNotSupportedException e) {
            throw new BuildException("This shouldn't happen", e, getLocation());
        }
        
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
    }

    private void setupTestArguments(CommandlineJava cmd, JUnitTest test) {
        cmd.createArgument().setValue(Constants.FILTERTRACE + test.getFiltertrace());
        cmd.createArgument().setValue(Constants.HALT_ON_ERROR + test.getHaltonerror());
        cmd.createArgument().setValue(Constants.HALT_ON_FAILURE + test.getHaltonfailure());
    }

    private void setupJUnitArguments(CommandlineJava cmd, JUnitTest test) {
        cmd.createArgument().setValue(Constants.SHOWOUTPUT + String.valueOf(showOutput));
        cmd.createArgument().setValue(Constants.OUTPUT_TO_FORMATTERS + String.valueOf(outputToFormatters));
        cmd.createArgument().setValue(Constants.LOG_FAILED_TESTS + String.valueOf(logFailedTests));
        cmd.createArgument().setValue(Constants.LOGTESTLISTENEREVENTS + String.valueOf(getEnableTestListenerEvents()));
    }

    private void setupFormatterArguments(CommandlineJava cmd, FormatterElement[] feArray, JUnitTest test) {
        StringBuffer formatterArg = new StringBuffer(STRING_BUFFER_SIZE);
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

    private Properties createPropertiesFromProject() {
        Hashtable p = getProject().getProperties();
        Properties props = new Properties();
        for (Enumeration e = p.keys(); e.hasMoreElements();) {
            Object key = e.nextElement();
            props.put(key, p.get(key));
        }
        return props;
    }

    private void writePropertiesToFile(Properties props, File propsFile) throws BuildException {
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

    private void configureExecute(Execute execute, CommandlineJava cmd, File vmWatcher) {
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

    private void handleProcessCompletion(File vmWatcher, File propsFile, 
                                       ExecuteWatchdog watchdog, FormatterElement[] feArray, 
                                       JUnitTest test, TestResultHolder result) {
        String vmCrashString = readVmCrashString(vmWatcher);
        
        boolean crash = (watchdog != null && watchdog.killedProcess())
            || !Constants.TERMINATED_SUCCESSFULLY.equals(vmCrashString);

        if (test.getMethods() != null && crash) {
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
            throw new BuildException("Could not delete temporary "
                                     + "properties file '"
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