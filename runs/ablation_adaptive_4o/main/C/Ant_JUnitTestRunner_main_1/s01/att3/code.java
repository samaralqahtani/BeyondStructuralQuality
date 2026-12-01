public static void main(String[] args) throws IOException {
    if (args.length == 0) {
        System.err.println("required argument TestClassName missing");
        System.exit(ERRORS);
    }

    boolean multipleTests = initializeGlobalSettings(args);
    Properties props = loadProperties(args);
    int returnCode = SUCCESS;

    if (multipleTests) {
        returnCode = executeMultipleTests(args[0], props);
    } else {
        returnCode = executeSingleTest(args[0], props, parseMethods(args), parseBoolean(args, Constants.HALT_ON_ERROR),
                parseBoolean(args, Constants.HALT_ON_FAILURE), parseBoolean(args, Constants.SHOWOUTPUT),parseBoolean(args, Constants.LOG_FAILED_TESTS));
    }

    registerNonCrash();
    System.exit(returnCode);
}

private static boolean initializeGlobalSettings(String[] args) {
    if (args[0].startsWith(Constants.TESTSFILE)) {
        args[0] = args[0].substring(Constants.TESTSFILE.length());
        return true;
    }
    return false;
}

private static Properties loadProperties(String[] args) throws IOException {
    Properties props = new Properties();
    for (int i = 1; i < args.length; i++) {
        processArgument(args[i], props);
    }
    overlaySystemProperties(props);
    return props;
}

private static void processArgument(String arg, Properties props) throws IOException {
    if (arg.startsWith(Constants.PROPSFILE)) {
        loadPropertiesFromFile(arg, props);
    }
}

private static void loadPropertiesFromFile(String arg, Properties props) throws IOException {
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

private static int executeMultipleTests(String testsFile, Properties props) {
    int returnCode = SUCCESS;
    try (BufferedReader reader = new BufferedReader(new FileReader(testsFile))) {
        String line;
        while ((line = reader.readLine()) != null) {
            returnCode = processTestLine(line, props, returnCode);
        }
    } catch (IOException e) {
        e.printStackTrace();
    }
    return returnCode;
}

private static int processTestLine(String line, Properties props, int returnCode) {
    StringTokenizer st = new StringTokenizer(line, ",");
    String testListSpec = st.nextToken();
    String testCaseName = extractTestCaseName(testListSpec);
    String[] testMethodNames = extractTestMethodNames(testListSpec);

    JUnitTest test = createJUnitTest(testCaseName, st, props);
    int code = launchTest(test, testMethodNames);

    return handleTestResult(test, code, returnCode);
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
    return JUnitTest.parseTestMethodNamesList(
        testListSpec.substring(colonIndex + 1).replace('+', ','));
}

private static JUnitTest createJUnitTest(String testCaseName, StringTokenizer st, Properties props) {
    JUnitTest test = new JUnitTest(testCaseName);
    test.setTodir(new File(st.nextToken()));
    test.setOutfile(st.nextToken());
    test.setProperties(props);
    return test;
}

private static int launchTest(JUnitTest test, String[] testMethodNames) {
    return launch(test, testMethodNames, parseBoolean(args, Constants.HALT_ON_ERROR), parseBoolean(args, Constants.HALT_ON_FAILURE),parseBoolean(args, Constants.SHOWOUTPUT),parseBoolean(args, Constants.LOG_FAILED_TESTS));
}

private static int handleTestResult(JUnitTest test, int code, int returnCode) {
    boolean errorOccurred = (code == ERRORS);
    boolean failureOccurred = (code != SUCCESS);

    if ((errorOccurred && parseBoolean(args, Constants.HALT_ON_ERROR)) || (failureOccurred && parseBoolean(args, Constants.HALT_ON_FAILURE))) {
        registerNonCrash();
        System.exit(code);
    } else {
        if (code > returnCode) {
            returnCode = code;
        }
        if (parseBoolean(args, Constants.LOG_FAILED_TESTS) && (errorOccurred || failureOccurred)) {
            System.out.println("TEST " + test.getName() + " FAILED");
        }
    }
    return returnCode;
}

private static int executeSingleTest(String testName, Properties props) {
    JUnitTest test = new JUnitTest(testName);
    test.setProperties(props);
    return launch(test, methods, haltOnError, filtertrace, haltOnFailure,
                  showOutput, outputToFormatters, logTestListenerEvents);
}