public static void main(String[] args) throws IOException {
    MainArguments mainArgs = parseArguments(args);
    
    // Add/overlay system properties on the properties from the Ant project
    Hashtable p = System.getProperties();
    for (Enumeration e = p.keys(); e.hasMoreElements();) {
        Object key = e.nextElement();
        mainArgs.props.put(key, p.get(key));
    }

    int returnCode = SUCCESS;
    if (multipleTests) {
        returnCode = executeMultipleTests(args[0], mainArgs);
    } else {
        returnCode = executeSingleTest(args[0], mainArgs);
    }

    registerNonCrash();
    System.exit(returnCode);
}

private static MainArguments parseArguments(String[] args) throws IOException {
    MainArguments mainArgs = new MainArguments();
    
    if (args.length == 0) {
        System.err.println("required argument TestClassName missing");
        System.exit(ERRORS);
    }

    if (args[0].startsWith(Constants.TESTSFILE)) {
        multipleTests = true;
        args[0] = args[0].substring(Constants.TESTSFILE.length());
    }

    for (int i = 1; i < args.length; i++) {
        processArgument(args[i], mainArgs);
    }
    
    return mainArgs;
}

private static void processArgument(String arg, MainArguments mainArgs) {
    if (arg.startsWith(Constants.METHOD_NAMES)) {
        processMethodNames(arg, mainArgs);
    } else if (arg.startsWith(Constants.HALT_ON_ERROR)) {
        mainArgs.haltError = Project.toBoolean(arg.substring(Constants.HALT_ON_ERROR.length()));
    } else if (arg.startsWith(Constants.HALT_ON_FAILURE)) {
        mainArgs.haltFail = Project.toBoolean(arg.substring(Constants.HALT_ON_FAILURE.length()));
    } else if (arg.startsWith(Constants.FILTERTRACE)) {
        mainArgs.stackfilter = Project.toBoolean(arg.substring(Constants.FILTERTRACE.length()));
    } else if (arg.startsWith(Constants.CRASHFILE)) {
        processCrashFile(arg);
    } else if (arg.startsWith(Constants.FORMATTER)) {
        processFormatter(arg);
    } else if (arg.startsWith(Constants.PROPSFILE)) {
        processPropsFile(arg, mainArgs);
    } else if (arg.startsWith(Constants.SHOWOUTPUT)) {
        mainArgs.showOut = Project.toBoolean(arg.substring(Constants.SHOWOUTPUT.length()));
    } else if (arg.startsWith(Constants.LOGTESTLISTENEREVENTS)) {
        mainArgs.logTestListenerEvents = Project.toBoolean(
            arg.substring(Constants.LOGTESTLISTENEREVENTS.length()));
    } else if (arg.startsWith(Constants.OUTPUT_TO_FORMATTERS)) {
        mainArgs.outputToFormat = Project.toBoolean(
            arg.substring(Constants.OUTPUT_TO_FORMATTERS.length()));
    } else if (arg.startsWith(Constants.LOG_FAILED_TESTS)) {
        mainArgs.logFailedTests = Project.toBoolean(
            arg.substring(Constants.LOG_FAILED_TESTS.length()));
    }
}

private static void processMethodNames(String arg, MainArguments mainArgs) {
    try {
        String methodsList = arg.substring(Constants.METHOD_NAMES.length());
        mainArgs.methods = JUnitTest.parseTestMethodNamesList(methodsList);
    } catch (IllegalArgumentException ex) {
        System.err.println("Invalid specification of test method names: " + arg);
        System.exit(ERRORS);
    }
}

private static void processCrashFile(String arg) {
    crashFile = arg.substring(Constants.CRASHFILE.length());
    registerTestCase(Constants.BEFORE_FIRST_TEST);
}

private static void processFormatter(String arg) {
    try {
        createAndStoreFormatter(arg.substring(Constants.FORMATTER.length()));
    } catch (BuildException be) {
        System.err.println(be.getMessage());
        System.exit(ERRORS);
    }
}

private static void processPropsFile(String arg, MainArguments mainArgs) {
    try {
        FileInputStream in = new FileInputStream(arg.substring(Constants.PROPSFILE.length()));
        mainArgs.props.load(in);
        in.close();
    } catch (IOException e) {
        System.err.println("Error loading properties file: " + e.getMessage());
        System.exit(ERRORS);
    }
}

private static int executeMultipleTests(String fileName, MainArguments mainArgs) {
    int returnCode = SUCCESS;
    try {
        BufferedReader reader = new BufferedReader(new java.io.FileReader(fileName));
        String line;
        while ((line = reader.readLine()) != null) {
            MultipleTestExecutionResult result = executeTestLine(line, mainArgs);
            if (result.errorOccurred || result.failureOccurred) {
                if ((result.errorOccurred && mainArgs.haltError)
                    || (result.failureOccurred && mainArgs.haltFail)) {
                    registerNonCrash();
                    System.exit(result.code);
                } else {
                    if (result.code > returnCode) {
                        returnCode = result.code;
                    }
                    if (mainArgs.logFailedTests) {
                        System.out.println("TEST " + result.test.getName() + " FAILED");
                    }
                }
            }
        }
        reader.close();
    } catch (IOException e) {
        e.printStackTrace();
    }
    return returnCode;
}

private static MultipleTestExecutionResult executeTestLine(String line, MainArguments mainArgs) {
    StringTokenizer st = new StringTokenizer(line, ",");
    String testListSpec = st.nextToken();
    
    String testCaseName;
    String[] testMethodNames;
    int colonIndex = testListSpec.indexOf(':');
    if (colonIndex == -1) {
        testCaseName = testListSpec;
        testMethodNames = null;
    } else {
        testCaseName = testListSpec.substring(0, colonIndex);
        testMethodNames = JUnitTest.parseTestMethodNamesList(
            testListSpec.substring(colonIndex + 1).replace('+', ','));
    }
    
    JUnitTest t = new JUnitTest(testCaseName);
    t.setTodir(new File(st.nextToken()));
    t.setOutfile(st.nextToken());
    t.setProperties(mainArgs.props);
    
    int code = launch(t, testMethodNames, mainArgs.haltError, mainArgs.stackfilter, 
                      mainArgs.haltFail, mainArgs.showOut, mainArgs.outputToFormat,
                      mainArgs.logTestListenerEvents);
    
    boolean errorOccurred = (code == ERRORS);
    boolean failureOccurred = (code != SUCCESS);
    
    return new MultipleTestExecutionResult(t, code, errorOccurred, failureOccurred);
}

private static int executeSingleTest(String testClassName, MainArguments mainArgs) {
    JUnitTest t = new JUnitTest(testClassName);
    t.setProperties(mainArgs.props);
    return launch(t, mainArgs.methods, mainArgs.haltError, mainArgs.stackfilter, 
                  mainArgs.haltFail, mainArgs.showOut, mainArgs.outputToFormat,
                  mainArgs.logTestListenerEvents);
}

// Helper classes to reduce complexity
private static class MainArguments {
    String[] methods = null;
    boolean haltError = false;
    boolean haltFail = false;
    boolean stackfilter = true;
    Properties props = new Properties();
    boolean showOut = false;
    boolean outputToFormat = true;
    boolean logFailedTests = true;
    boolean logTestListenerEvents = false;
}

private static class MultipleTestExecutionResult {
    JUnitTest test;
    int code;
    boolean errorOccurred;
    boolean failureOccurred;
    
    MultipleTestExecutionResult(JUnitTest test, int code, boolean errorOccurred, boolean failureOccurred) {
        this.test = test;
        this.code = code;
        this.errorOccurred = errorOccurred;
        this.failureOccurred = failureOccurred;
    }
}