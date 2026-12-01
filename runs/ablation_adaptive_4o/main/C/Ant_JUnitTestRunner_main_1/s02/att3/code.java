public static void main(String[] args) throws IOException {
    if (args.length == 0) {
        System.err.println("required argument TestClassName missing");
        System.exit(ERRORS);
    }

    boolean multipleTests = initializeTestRunner(args);
    Properties props = loadProperties(args);
    int returnCode = SUCCESS;

    if (multipleTests) {
        returnCode = processMultipleTests(args[0], props);
    } else {
        returnCode = processSingleTest(args[0], props);
    }

    registerNonCrash();
    System.exit(returnCode);
}

private static boolean initializeTestRunner(String[] args) {
    if (args[0].startsWith(Constants.TESTSFILE)) {
        args[0] = args[0].substring(Constants.TESTSFILE.length());
        return true;
    }
    return false;
}

private static Properties loadProperties(String[] args) throws IOException {
    Properties props = new Properties();
    String[] methods = null;
    boolean haltOnError = false;
    boolean haltOnFailure = false;
    boolean filtertrace = true;
    boolean showOutput = false;
    boolean outputToFormatters = true;
    boolean logTestListenerEvents = false;
    boolean logFailedTests = true;

    for (int i = 1; i < args.length; i++) {
        String arg = args[i];
        if (arg.startsWith(Constants.METHOD_NAMES)) {
            methods = parseMethods(arg);
        } else if (arg.startsWith(Constants.HALT_ON_ERROR)) {
            haltOnError = parseBoolean(arg, Constants.HALT_ON_ERROR);
        } else if (arg.startsWith(Constants.HALT_ON_FAILURE)) {
            haltOnFailure = parseBoolean(arg, Constants.HALT_ON_FAILURE);
        } else if (arg.startsWith(Constants.FILTERTRACE)) {
            filtertrace = parseBoolean(arg, Constants.FILTERTRACE);
        } else if (arg.startsWith(Constants.CRASHFILE)) {
            crashFile = arg.substring(Constants.CRASHFILE.length());
            registerTestCase(Constants.BEFORE_FIRST_TEST);
        } else if (arg.startsWith(Constants.FORMATTER)) {
            createFormatter(arg);
        } else if (arg.startsWith(Constants.PROPSFILE)) {
            loadPropertiesFromFile(arg, props);
        } else if (arg.startsWith(Constants.SHOWOUTPUT)) {
            showOutput = parseBoolean(arg, Constants.SHOWOUTPUT);
        } else if (arg.startsWith(Constants.LOGTESTLISTENEREVENTS)) {
            logTestListenerEvents = parseBoolean(arg, Constants.LOGTESTLISTENEREVENTS);
        } else if (arg.startsWith(Constants.OUTPUT_TO_FORMATTERS)) {
            outputToFormatters = parseBoolean(arg, Constants.OUTPUT_TO_FORMATTERS);
        } else if (arg.startsWith(Constants.LOG_FAILED_TESTS)) {
            logFailedTests = parseBoolean(arg, Constants.LOG_FAILED_TESTS);
        }
    }

    overlaySystemProperties(props);
    return props;
}

private static String[] parseMethods(String arg) {
    try {
        return JUnitTest.parseTestMethodNamesList(arg.substring(Constants.METHOD_NAMES.length()));
    } catch (IllegalArgumentException ex) {
        System.err.println("Invalid specification of test method names: " + arg);
        System.exit(ERRORS);
        return null; // Unreachable, but required for compilation
    }
}

private static boolean parseBoolean(String arg, String prefix) {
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

private static void loadPropertiesFromFile(String arg, Properties props) throws IOException {
    FileInputStream in = null;
    try {
        in = new FileInputStream(arg.substring(Constants.PROPSFILE.length()));
        props.load(in);
    } finally {
        if (in != null) {
            in.close();
        }
    }
}

private static void overlaySystemProperties(Properties props) {
    Hashtable systemProps = System.getProperties();
    for (Enumeration e = systemProps.keys(); e.hasMoreElements();) {
        Object key = e.nextElement();
        props.put(key, systemProps.get(key));
    }
}

private static int processMultipleTests(String testsFile, Properties props) {
    int returnCode = SUCCESS;
    BufferedReader reader = null;
    try {
        reader = new BufferedReader(new java.io.FileReader(testsFile));
        String line;
        while ((line = reader.readLine()) != null) {
            returnCode = processTestLine(line, props, returnCode);
        }
    } catch (IOException e) {
        e.printStackTrace();
    } finally {
        if (reader != null) {
            try {
                reader.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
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
    return JUnitTest.parseTestMethodNamesList(testListSpec.substring(colonIndex + 1).replace('+', ','));
}

private static JUnitTest createJUnitTest(String testCaseName, StringTokenizer st, Properties props) {
    JUnitTest test = new JUnitTest(testCaseName);
    test.setTodir(new File(st.nextToken()));
    test.setOutfile(st.nextToken());
    test.setProperties(props);
    return test;
}

private static int launchTest(JUnitTest test, String[] testMethodNames) {
    return launch(test, testMethodNames, false, true, false, false, true, false);
}

private static int handleTestResult(JUnitTest test, int code, int returnCode) {
    boolean errorOccurred = (code == ERRORS);
    boolean failureOccurred = (code != SUCCESS);

    if ((errorOccurred && false) || (failureOccurred && false)) {
        registerNonCrash();
        System.exit(code);
    } else {
        if (code > returnCode) {
            returnCode = code;
        }
        if (true && (errorOccurred || failureOccurred)) {
            System.out.println("TEST " + test.getName() + " FAILED");
        }
    }
    return returnCode;
}

private static int processSingleTest(String testName, Properties props) {
    JUnitTest test = new JUnitTest(testName);
    test.setProperties(props);
    return launch(test, null, false, true, false, false, true, false);
}