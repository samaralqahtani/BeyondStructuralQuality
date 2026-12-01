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
        returnCode = executeMultipleTests(args, mainArgs);
    } else {
        returnCode = executeSingleTest(args, mainArgs);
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

private static void processArgument(String arg, MainArguments mainArgs) throws IOException {
    if (arg.startsWith(Constants.METHOD_NAMES)) {
        parseMethodNames(arg, mainArgs);
    } else if (arg.startsWith(Constants.HALT_ON_ERROR)) {
        mainArgs.haltError = Project.toBoolean(arg.substring(Constants.HALT_ON_ERROR.length()));
    } else if (arg.startsWith(Constants.HALT_ON_FAILURE)) {
        mainArgs.haltFail = Project.toBoolean(arg.substring(Constants.HALT_ON_FAILURE.length()));
    } else if (arg.startsWith(Constants.FILTERTRACE)) {
        mainArgs.stackfilter = Project.toBoolean(arg.substring(Constants.FILTERTRACE.length()));
    } else if (arg.startsWith(Constants.CRASHFILE)) {
        crashFile = arg.substring(Constants.CRASHFILE.length());
        registerTestCase(Constants.BEFORE_FIRST_TEST);
    } else if (arg.startsWith(Constants.FORMATTER)) {
        try {
            createAndStoreFormatter(arg.substring(Constants.FORMATTER.length()));
        } catch (BuildException be) {
            System.err.println(be.getMessage());
            System.exit(ERRORS);
        }
    } else if (arg.startsWith(Constants.PROPSFILE)) {
        loadProperties(arg, mainArgs);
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

private static void parseMethodNames(String arg, MainArguments mainArgs) {
    try {
        String methodsList = arg.substring(Constants.METHOD_NAMES.length());
        mainArgs.methods = JUnitTest.parseTestMethodNamesList(methodsList);
    } catch (IllegalArgumentException ex) {
        System.err.println("Invalid specification of test method names: " + arg);
        System.exit(ERRORS);
    }
}

private static void loadProperties(String arg, MainArguments mainArgs) throws IOException {
    FileInputStream in = new FileInputStream(arg.substring(Constants.PROPSFILE.length()));
    mainArgs.props.load(in);
    in.close();
}

private static int executeMultipleTests(String[] args, MainArguments mainArgs) {
    int returnCode = SUCCESS;
    try {
        BufferedReader reader = new BufferedReader(new java.io.FileReader(args[0]));
        String line;
        while ((line = reader.readLine()) != null) {
            TestExecutionResult result = executeTestFromLine(line, mainArgs);
            if (result.errorOccurred || result.failureOccurred) {
                if (shouldHalt(mainArgs, result)) {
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

private static TestExecutionResult executeTestFromLine(String line, MainArguments mainArgs) 
        throws IOException {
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
                     
    TestExecutionResult result = new TestExecutionResult();
    result.test = t;
    result.code = code;
    result.errorOccurred = (code == ERRORS);
    result.failureOccurred = (code != SUCCESS);
    return result;
}

private static boolean shouldHalt(MainArguments mainArgs, TestExecutionResult result) {
    return (result.errorOccurred && mainArgs.haltError) || 
           (result.failureOccurred && mainArgs.haltFail);
}

private static int executeSingleTest(String[] args, MainArguments mainArgs) {
    JUnitTest t = new JUnitTest(args[0]);
    t.setProperties(mainArgs.props);
    return launch(t, mainArgs.methods, mainArgs.haltError, mainArgs.stackfilter, 
                 mainArgs.haltFail, mainArgs.showOut, mainArgs.outputToFormat,
                 mainArgs.logTestListenerEvents);
}

// Helper classes to reduce parameter passing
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

private static class TestExecutionResult {
    JUnitTest test;
    int code = 0;
    boolean errorOccurred = false;
    boolean failureOccurred = false;
}