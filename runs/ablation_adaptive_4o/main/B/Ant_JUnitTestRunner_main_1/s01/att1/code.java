public static void main(String[] args) throws IOException {
    if (args.length == 0) {
        System.err.println("required argument TestClassName missing");
        System.exit(ERRORS);
    }

    initializeTestRunner(args);
}

private static void initializeTestRunner(String[] args) throws IOException {
    String[] methods = null;
    Properties props = new Properties();
    TestRunnerConfig config = parseArguments(args, props);

    // Add/overlay system properties on the properties from the Ant project
    overlaySystemProperties(props);

    int returnCode = SUCCESS;
    if (multipleTests) {
        returnCode = executeMultipleTests(args[0], props, config);
    } else {
        returnCode = executeSingleTest(args[0], methods, props, config);
    }

    registerNonCrash();
    System.exit(returnCode);
}

private static TestRunnerConfig parseArguments(String[] args, Properties props) throws IOException {
    TestRunnerConfig config = new TestRunnerConfig();

    if (args[0].startsWith(Constants.TESTSFILE)) {
        multipleTests = true;
        args[0] = args[0].substring(Constants.TESTSFILE.length());
    }

    for (int i = 1; i < args.length; i++) {
        String arg = args[i];
        if (arg.startsWith(Constants.METHOD_NAMES)) {
            config.methods = parseMethodNames(arg);
        } else if (arg.startsWith(Constants.HALT_ON_ERROR)) {
            config.haltError = parseBooleanArg(arg, Constants.HALT_ON_ERROR);
        } else if (arg.startsWith(Constants.HALT_ON_FAILURE)) {
            config.haltFail = parseBooleanArg(arg, Constants.HALT_ON_FAILURE);
        } else if (arg.startsWith(Constants.FILTERTRACE)) {
            config.stackfilter = parseBooleanArg(arg, Constants.FILTERTRACE);
        } else if (arg.startsWith(Constants.CRASHFILE)) {
            crashFile = arg.substring(Constants.CRASHFILE.length());
            registerTestCase(Constants.BEFORE_FIRST_TEST);
        } else if (arg.startsWith(Constants.FORMATTER)) {
            createFormatter(arg);
        } else if (arg.startsWith(Constants.PROPSFILE)) {
            loadProperties(arg, props);
        } else if (arg.startsWith(Constants.SHOWOUTPUT)) {
            config.showOut = parseBooleanArg(arg, Constants.SHOWOUTPUT);
        } else if (arg.startsWith(Constants.LOGTESTLISTENEREVENTS)) {
            config.logTestListenerEvents = parseBooleanArg(arg, Constants.LOGTESTLISTENEREVENTS);
        } else if (arg.startsWith(Constants.OUTPUT_TO_FORMATTERS)) {
            config.outputToFormat = parseBooleanArg(arg, Constants.OUTPUT_TO_FORMATTERS);
        } else if (arg.startsWith(Constants.LOG_FAILED_TESTS)) {
            config.logFailedTests = parseBooleanArg(arg, Constants.LOG_FAILED_TESTS);
        }
    }

    return config;
}

private static String[] parseMethodNames(String arg) {
    try {
        String methodsList = arg.substring(Constants.METHOD_NAMES.length());
        return JUnitTest.parseTestMethodNamesList(methodsList);
    } catch (IllegalArgumentException ex) {
        System.err.println("Invalid specification of test method names: " + arg);
        System.exit(ERRORS);
        return null; // Unreachable, but required for compilation
    }
}

private static boolean parseBooleanArg(String arg, String prefix) {
    return Project.toBoolean(arg.substring(prefix.length()));
}

private static void createFormatter(String arg) {
    try {
        createAndStoreFormatter(arg.substring(Constants.FORMATTER.length()));
    } catch (BuildException be) {
        System.err.println(be.getMessage());
        System.exit(ERRORS);
    }
}

private static void loadProperties(String arg, Properties props) throws IOException {
    try (FileInputStream in = new FileInputStream(arg.substring(Constants.PROPSFILE.length()))) {
        props.load(in);
    }
}

private static void overlaySystemProperties(Properties props) {
    Hashtable systemProps = System.getProperties();
    for (Enumeration e = systemProps.keys(); e.hasMoreElements();) {
        Object key = e.nextElement();
        props.put(key, systemProps.get(key));
    }
}

private static int executeMultipleTests(String testsFile, Properties props, TestRunnerConfig config) {
    int returnCode = SUCCESS;

    try (BufferedReader reader = new BufferedReader(new FileReader(testsFile))) {
        String line;
        while ((line = reader.readLine()) != null) {
            TestExecutionResult result = executeTestFromLine(line, props, config);
            returnCode = handleTestResult(result, returnCode, config);
        }
    } catch (IOException e) {
        e.printStackTrace();
    }

    return returnCode;
}

private static TestExecutionResult executeTestFromLine(String line, Properties props, TestRunnerConfig config) {
    StringTokenizer st = new StringTokenizer(line, ",");
    String testListSpec = st.nextToken();
    String testCaseName = extractTestCaseName(testListSpec);
    String[] testMethodNames = extractTestMethodNames(testListSpec);

    JUnitTest test = new JUnitTest(testCaseName);
    test.setTodir(new File(st.nextToken()));
    test.setOutfile(st.nextToken());
    test.setProperties(props);

    int code = launch(test, testMethodNames, config.haltError, config.stackfilter, config.haltFail,
            config.showOut, config.outputToFormat, config.logTestListenerEvents);

    return new TestExecutionResult(test, code);
}

private static String extractTestCaseName(String testListSpec) {
    int colonIndex = testListSpec.indexOf(':');
    return (colonIndex == -1) ? testListSpec : testListSpec.substring(0, colonIndex);
}

private static String[] extractTestMethodNames(String testListSpec) {
    int colonIndex = testListSpec.indexOf(':');
    if (colonIndex == -1) {
        return null;
    }
    return JUnitTest.parseTestMethodNamesList(testListSpec.substring(colonIndex + 1).replace('+', ','));
}

private static int handleTestResult(TestExecutionResult result, int currentReturnCode, TestRunnerConfig config) {
    boolean errorOccurred = (result.code == ERRORS);
    boolean failureOccurred = (result.code != SUCCESS);

    if ((errorOccurred && config.haltError) || (failureOccurred && config.haltFail)) {
        registerNonCrash();
        System.exit(result.code);
    }

    if (errorOccurred || failureOccurred) {
        if (result.code > currentReturnCode) {
            currentReturnCode = result.code;
        }
        if (config.logFailedTests) {
            System.out.println("TEST " + result.test.getName() + " FAILED");
        }
    }

    return currentReturnCode;
}

private static int executeSingleTest(String testName, String[] methods, Properties props, TestRunnerConfig config) {
    JUnitTest test = new JUnitTest(testName);
    test.setProperties(props);

    return launch(test, methods, config.haltError, config.stackfilter, config.haltFail,
            config.showOut, config.outputToFormat, config.logTestListenerEvents);
}

private static class TestRunnerConfig {
    boolean haltError = false;
    boolean haltFail = false;
    boolean stackfilter = true;
    boolean showOut = false;
    boolean outputToFormat = true;
    boolean logFailedTests = true;
    boolean logTestListenerEvents = false;
    String[] methods = null;
}

private static class TestExecutionResult {
    JUnitTest test;
    int code;

    TestExecutionResult(JUnitTest test, int code) {
        this.test = test;
        this.code = code;
    }
}