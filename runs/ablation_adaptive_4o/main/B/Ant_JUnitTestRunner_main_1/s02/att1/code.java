public static void main(String[] args) throws IOException {
    if (args.length == 0) {
        System.err.println("required argument TestClassName missing");
        System.exit(ERRORS);
    }

    initializeTestRunner(args);
}

private static void initializeTestRunner(String[] args) throws IOException {
    String[] methods = null;
    boolean haltError = false;
    boolean haltFail = false;
    boolean stackfilter = true;
    Properties props = new Properties();
    boolean showOut = false;
    boolean outputToFormat = true;
    boolean logFailedTests = true;
    boolean logTestListenerEvents = false;

    if (args[0].startsWith(Constants.TESTSFILE)) {
        multipleTests = true;
        args[0] = args[0].substring(Constants.TESTSFILE.length());
    }

    parseArguments(args, props);

    Hashtable systemProps = System.getProperties();
    for (Enumeration e = systemProps.keys(); e.hasMoreElements();) {
        Object key = e.nextElement();
        props.put(key, systemProps.get(key));
    }

    int returnCode = multipleTests ? executeMultipleTests(args[0], props, haltError, haltFail, stackfilter, showOut, outputToFormat, logTestListenerEvents, logFailedTests)
                                   : executeSingleTest(args[0], methods, props, haltError, haltFail, stackfilter, showOut, outputToFormat, logTestListenerEvents);

    registerNonCrash();
    System.exit(returnCode);
}

private static void parseArguments(String[] args, Properties props) throws IOException {
    for (int i = 1; i < args.length; i++) {
        String arg = args[i];
        if (arg.startsWith(Constants.METHOD_NAMES)) {
            methods = parseMethodNames(arg);
        } else if (arg.startsWith(Constants.HALT_ON_ERROR)) {
            haltError = parseBooleanArg(arg, Constants.HALT_ON_ERROR);
        } else if (arg.startsWith(Constants.HALT_ON_FAILURE)) {
            haltFail = parseBooleanArg(arg, Constants.HALT_ON_FAILURE);
        } else if (arg.startsWith(Constants.FILTERTRACE)) {
            stackfilter = parseBooleanArg(arg, Constants.FILTERTRACE);
        } else if (arg.startsWith(Constants.CRASHFILE)) {
            crashFile = arg.substring(Constants.CRASHFILE.length());
            registerTestCase(Constants.BEFORE_FIRST_TEST);
        } else if (arg.startsWith(Constants.FORMATTER)) {
            createFormatter(arg);
        } else if (arg.startsWith(Constants.PROPSFILE)) {
            loadProperties(arg, props);
        } else if (arg.startsWith(Constants.SHOWOUTPUT)) {
            showOut = parseBooleanArg(arg, Constants.SHOWOUTPUT);
        } else if (arg.startsWith(Constants.LOGTESTLISTENEREVENTS)) {
            logTestListenerEvents = parseBooleanArg(arg, Constants.LOGTESTLISTENEREVENTS);
        } else if (arg.startsWith(Constants.OUTPUT_TO_FORMATTERS)) {
            outputToFormat = parseBooleanArg(arg, Constants.OUTPUT_TO_FORMATTERS);
        } else if (arg.startsWith(Constants.LOG_FAILED_TESTS)) {
            logFailedTests = parseBooleanArg(arg, Constants.LOG_FAILED_TESTS);
        }
    }
}

private static String[] parseMethodNames(String arg) {
    try {
        String methodsList = arg.substring(Constants.METHOD_NAMES.length());
        return JUnitTest.parseTestMethodNamesList(methodsList);
    } catch (IllegalArgumentException ex) {
        System.err.println("Invalid specification of test method names: " + arg);
        System.exit(ERRORS);
    }
    return null;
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
    FileInputStream in = new FileInputStream(arg.substring(Constants.PROPSFILE.length()));
    props.load(in);
    in.close();
}

private static int executeMultipleTests(String testFile, Properties props, boolean haltError, boolean haltFail, boolean stackfilter, boolean showOut, boolean outputToFormat, boolean logTestListenerEvents, boolean logFailedTests) {
    int returnCode = SUCCESS;
    try (BufferedReader reader = new BufferedReader(new FileReader(testFile))) {
        String line;
        while ((line = reader.readLine()) != null) {
            int code = executeTestFromLine(line, props, haltError, haltFail, stackfilter, showOut, outputToFormat, logTestListenerEvents, logFailedTests);
            if (code > returnCode) {
                returnCode = code;
            }
        }
    } catch (IOException e) {
        e.printStackTrace();
    }
    return returnCode;
}

private static int executeTestFromLine(String line, Properties props, boolean haltError, boolean haltFail, boolean stackfilter, boolean showOut, boolean outputToFormat, boolean logTestListenerEvents, boolean logFailedTests) {
    StringTokenizer st = new StringTokenizer(line, ",");
    String testListSpec = st.nextToken();
    String testCaseName = extractTestCaseName(testListSpec);
    String[] testMethodNames = extractTestMethodNames(testListSpec);

    JUnitTest test = new JUnitTest(testCaseName);
    test.setTodir(new File(st.nextToken()));
    test.setOutfile(st.nextToken());
    test.setProperties(props);

    int code = launch(test, testMethodNames, haltError, stackfilter, haltFail, showOut, outputToFormat, logTestListenerEvents);
    handleTestResult(code, test, haltError, haltFail, logFailedTests);
    return code;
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

private static void handleTestResult(int code, JUnitTest test, boolean haltError, boolean haltFail, boolean logFailedTests) {
    boolean errorOccurred = (code == ERRORS);
    boolean failureOccurred = (code != SUCCESS);

    if ((errorOccurred && haltError) || (failureOccurred && haltFail)) {
        registerNonCrash();
        System.exit(code);
    } else if (logFailedTests && (errorOccurred || failureOccurred)) {
        System.out.println("TEST " + test.getName() + " FAILED");
    }
}

private static int executeSingleTest(String testName, String[] methods, Properties props, boolean haltError, boolean haltFail, boolean stackfilter, boolean showOut, boolean outputToFormat, boolean logTestListenerEvents) {
    JUnitTest test = new JUnitTest(testName);
    test.setProperties(props);
    return launch(test, methods, haltError, stackfilter, haltFail, showOut, outputToFormat, logTestListenerEvents);
}