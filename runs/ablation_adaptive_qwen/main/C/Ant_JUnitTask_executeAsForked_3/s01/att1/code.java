private TestResultHolder executeAsForked(JUnitTest test,
                                             ExecuteWatchdog watchdog,
                                             File casesFile)
        throws BuildException
{

        if (perm != null) {
            log("Permissions ignored when running in forked mode!",
                Project.MSG_WARN);
        }

        CommandlineJava cmd = prepareCommandLine(test, casesFile);
        
        configureCommandArguments(cmd, test, casesFile);
        
        File propsFile = createPropertiesFile();
        
        Execute execute = createExecuteInstance(watchdog);
        configureExecute(execute, cmd);
        
        TestResultHolder result = executeProcess(execute);
        
        handleResultFiles(result, watchdog, test, casesFile, propsFile);
        
        return result;
    }

    private CommandlineJava prepareCommandLine(JUnitTest test, File casesFile) throws BuildlineJava) (getCommandline().clone());
        } catch (CloneNotSupportedException e) {
            throw new BuildException("This shouldn't happen", e, getLocation());
        }
    }

    private void configureCommandArguments(CommandlineJava cmd, JUnitTest test, File casesFile) {
        addTestArguments(cmd, test, casesFile);
        addConfigurationArguments(cmd, test);
        addFormatterArguments(cmd, test);
    }

    private void addTestArguments(CommandlineJava cmd, JUnitTest test, File casesFile) {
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

    private void addConfigurationArguments(CommandlineJava cmd, JUnitTest test) {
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
        final FormatterElement[] feArray = mergeFormatters(test);
        for (int i = 0; i < feArray.length; i++) {
            FormatterElement fe = feArray[i];
            if (fe.shouldUse(this)) {
                StringBuffer formatterArg = new StringBuffer(STRING_BUFFER_SIZE);
                formatterArg.append(Constants.FORMATTER);
                formatterArg.append(fe.getClassname());
                File outFile = getOutput(fe, test);
                if (outFile != null) {
                    formatterArg.append(",");
                    formatterArg.append(outFile);
                }
                cmd.createArgument().setValue(formatterArg.toString());
            }
        }
    }

    private File createPropertiesFile() throws BuildException {
        File vmWatcher = createTempPropertiesFile("junitvmwatcher");
        cmd.createArgument().setValue(Constants.CRASHFILE + vmWatcher.getAbsolutePath());
        
        File propsFile = createTempPropertiesFile("junit");
        cmd.createArgument().setValue(Constants.PROPSFILE + propsFile.getAbsolutePath());
        
        Hashtable p = getProject().getProperties();
        Properties props = new Properties();
        for (Enumeration e = p.keys(); e.hasMoreElements();) {
            Object key = e.nextElement();
            props.put(key, p.get(key));
        }
        
        writePropertiesToFile(props, propsFile);
        
        return propsFile;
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

    private void configureExecute(Execute execute, CommandlineJava cmd) {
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

    private TestResultHolder executeProcess(Execute execute) throws BuildException {
        TestResultHolder result = new TestResultHolder();
        try {
            result.exitCode = execute.execute();
        } catch (IOException e) {
            throw new BuildException("Process fork failed.", e, getLocation());
        }
        return result;
    }

    private void handleResultFiles(TestResultHolder result, ExecuteWatchdog watchdog, 
                                  JUnitTest test, File casesFile, File propsFile) throws BuildException {
        // This logic remains complex due to the nature of the original implementation
        // but has been extracted to improve readability
        String vmCrashString = "unknown";
        BufferedReader br = null;
        File vmWatcher = null; // Need to track this from earlier
        
        try {
            // Find the vmWatcher file path from command arguments
            String[] args = getCommandline().getCommandline();
            for (int i = 0; i < args.length; i++) {
                if (args[i].startsWith(Constants.CRASHFILE)) {
                    String watcherPath = args[i].substring(Constants.CRASHFILE.length());
                    vmWatcher = new File(watcherPath);
                    break;
                }
            }
            
            if (vmWatcher != null && vmWatcher.exists()) {
                br = new BufferedReader(new FileReader(vmWatcher));
                vmCrashString = br.readLine();
            } else {
                vmCrashString = "Monitor file missing, location not writable, testcase not started or mixing ant versions?";
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            FileUtils.close(br);
            if (vmWatcher != null && vmWatcher.exists()) {
                FILE_UTILS.tryHardToDelete(vmWatcher);
            }
        }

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
            throw new BuildException("Could not delete temporary "
                                     + "properties file '"
                                     + propsFile.getAbsolutePath() + "'.");
        }
    }