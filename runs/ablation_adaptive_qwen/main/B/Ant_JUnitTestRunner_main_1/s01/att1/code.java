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
        parseArgument(args[i], mainArgs);
    }
    
    return mainArgs;
}

private static void parseArgument(String arg, MainArguments mainArgs) throws IOException {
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
        parseFormatter(arg);
    } else if (arg.startsWith(Constants.PROPSFILE)) {
        parsePropertiesFile(arg, mainArgs);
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

private static void parseFormatter(String arg) {
    try {
        createAndStoreFormatter(arg.substring(Constants.FORMATTER.length()));
    } catch (BuildException be) {
        System.err.println(be.getMessage());
        System.exit(ERRORS);
    }
}

private static void parsePropertiesFile(String arg, MainArguments mainArgs) throws IOException {
    FileInputStream in = new FileInputStream(arg.substring(Constants.PROPSFILE.length()));
    mainArgs.props.load(in);
    in.close();
}

private static int executeMultipleTests(String fileName, MainArguments mainArgs) {
    try {
        BufferedReader reader = new BufferedReader(new java.io.FileReader(fileName));
        String line = null;
        int returnCode = SUCCESS;
        
        while ((line = reader.readLine()) != null) {
            TestExecutionResult result = executeTestLine(line, mainArgs);
            if (shouldExitEarly(result, mainArgs)) {
                registerNonCrash();
                System.exit(result.code);
            } else if (result.hasFailure()) {
                if (result.code > returnCode) {
                    returnCode = result.code;
                }
                if (mainArgs.logFailedTests) {
                    System.out.println("TEST " + result.test.getName() + " FAILED");
                }
            }
        }
        return returnCode;
    } catch (IOException e) {
        e.printStackTrace();
        return ERRORS;
    }
}

private static TestExecutionResult executeTestLine(String line, MainArguments mainArgs) {
    StringTokenizer st = new StringTokenizer(line, ",");
    String testListSpec = st.nextToken();
    
    TestMethodNames testMethodInfo = parseTestMethodInfo(testListSpec);
    JUnitTest t = new JUnitTest(testMethodInfo.testCaseName);
    
    t.setTodir(new File(st.nextToken()));
    t.setOutfile(st.nextToken());
    t.setProperties(mainArgs.props);
    
    int code = launch(t, testMethodInfo.testMethodNames, mainArgs.haltError, 
                     mainArgs.stackfilter, mainArgs.haltFail, mainArgs.showOut, 
                     mainArgs.outputToFormat, mainArgs.logTestListenerEvents);
                     
    return new TestExecutionResult(t, code);
}

private static TestMethodNames parseTestMethodInfo(String testListSpec) {
    int colonIndex = testListSpec.indexOf(':');
    if (colonIndex == -1) {
        return new TestMethodNames(testListSpec, null);
    } else {
        String testCaseName = testListSpec.substring(0, colonIndex);
        String[] testMethodNames = JUnitTest.parseTestMethodNamesList(
            testListSpec.substring(colonIndex + 1).replace('+', ','));
        return new TestMethodNames(testCaseName, testMethodNames);
    }
}

private static boolean shouldExitEarly(TestExecutionResult result, MainArguments mainArgs) {
    return (result.errorOccurred && mainArgs.haltError) || 
           (result.failureOccurred && mainArgs.haltFail);
}

private static int executeSingleTest(String testName, MainArguments mainArgs) {
    JUnitTest t = new JUnitTest(testName);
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

private static class TestExecutionResult {
    JUnitTest test;
    int code;
    boolean errorOccurred;
    boolean failureOccurred;
    
    TestExecutionResult(JUnitTest test, int code) {
        this.test = test;
        this.code = code;
        this.errorOccurred = (code == ERRORS);
        this.failureOccurred = (code != SUCCESS);
    }
    
    boolean hasFailure() {
        return errorOccurred || failureOccurred;
    }
}

private static class TestMethodNames {
    String testCaseName;
    String[] testMethodNames;
    
    TestMethodNames(String testCaseName, String[] testMethodNames) {
        this.testCaseName = testCaseName;
        this.testMethodNames = testMethodNames;
    }
}