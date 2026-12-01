public static void main(String[] args) throws IOException {
    if (args.length == 0) {
        System.err.println("required argument TestClassName missing");
        System.exit(ERRORS);
    }

    Configuration config = parseArguments(args);
    
    // Add/overlay system properties on the properties from the Ant project
    Hashtable p = System.getProperties();
    for (Enumeration e = p.keys(); e.hasMoreElements();) {
        Object key = e.nextElement();
        config.props.put(key, p.get(key));
    }

    int returnCode = SUCCESS;
    if (multipleTests) {
        returnCode = runMultipleTests(args[0], config);
    } else {
        JUnitTest t = new JUnitTest(args[0]);
        t.setProperties(config.props);
        returnCode = launch(t, config.methods, config.haltError, config.stackfilter, 
                           config.haltFail, config.showOut, config.outputToFormat,
                           config.logTestListenerEvents);
    }

    registerNonCrash();
    System.exit(returnCode);
}

private static class Configuration {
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

private static Configuration parseArguments(String[] args) {
    Configuration config = new Configuration();
    
    if (args[0].startsWith(Constants.TESTSFILE)) {
        multipleTests = true;
        args[0] = args[0].substring(Constants.TESTSFILE.length());
    }

    for (int i = 1; i < args.length; i++) {
        if (args[i].startsWith(Constants.METHOD_NAMES)) {
            parseMethodNames(args[i], config);
        } else if (args[i].startsWith(Constants.HALT_ON_ERROR)) {
            config.haltError = Project.toBoolean(args[i].substring(Constants.HALT_ON_ERROR.length()));
        } else if (args[i].startsWith(Constants.HALT_ON_FAILURE)) {
            config.haltFail = Project.toBoolean(args[i].substring(Constants.HALT_ON_FAILURE.length()));
        } else if (args[i].startsWith(Constants.FILTERTRACE)) {
            config.stackfilter = Project.toBoolean(args[i].substring(Constants.FILTERTRACE.length()));
        } else if (args[i].startsWith(Constants.CRASHFILE)) {
            handleCrashFile(args[i]);
        } else if (args[i].startsWith(Constants.FORMATTER)) {
            handleFormatter(args[i]);
        } else if (args[i].startsWith(Constants.PROPSFILE)) {
            handlePropsFile(args[i], config);
        } else if (args[i].startsWith(Constants.SHOWOUTPUT)) {
            config.showOut = Project.toBoolean(args[i].substring(Constants.SHOWOUTPUT.length()));
        } else if (args[i].startsWith(Constants.LOGTESTLISTENEREVENTS)) {
            config.logTestListenerEvents = Project.toBoolean(
                args[i].substring(Constants.LOGTESTLISTENEREVENTS.length()));
        } else if (args[i].startsWith(Constants.OUTPUT_TO_FORMATTERS)) {
            config.outputToFormat = Project.toBoolean(
                args[i].substring(Constants.OUTPUT_TO_FORMATTERS.length()));
        } else if (args[i].startsWith(Constants.LOG_FAILED_TESTS)) {
            config.logFailedTests = Project.toBoolean(
                args[i].substring(Constants.LOG_FAILED_TESTS.length()));
        }
    }
    
    return config;
}

private static void parseMethodNames(String arg, Configuration config) {
    try {
        String methodsList = arg.substring(Constants.METHOD_NAMES.length());
        config.methods = JUnitTest.parseTestMethodNamesList(methodsList);
    } catch (IllegalArgumentException ex) {
        System.err.println("Invalid specification of test method names: " + arg);
        System.exit(ERRORS);
    }
}

private static void handleCrashFile(String arg) {
    crashFile = arg.substring(Constants.CRASHFILE.length());
    registerTestCase(Constants.BEFORE_FIRST_TEST);
}

private static void handleFormatter(String arg) {
    try {
        createAndStoreFormatter(arg.substring(Constants.FORMATTER.length()));
    } catch (BuildException be) {
        System.err.println(be.getMessage());
        System.exit(ERRORS);
    }
}

private static void handlePropsFile(String arg, Configuration config) {
    try {
        FileInputStream in = new FileInputStream(arg.substring(Constants.PROPSFILE.length()));
        config.props.load(in);
        in.close();
    } catch (IOException e) {
        e.printStackTrace();
    }
}

private static int runMultipleTests(String fileName, Configuration config) {
    int returnCode = SUCCESS;
    try {
        BufferedReader reader = new BufferedReader(new java.io.FileReader(fileName));
        String line;
        while ((line = reader.readLine()) != null) {
            TestExecutionResult result = executeTestLine(line, config);
            if (result.errorOccurred || result.failureOccurred) {
                if (shouldHalt(result, config)) {
                    registerNonCrash();
                    System.exit(result.code);
                } else {
                    if (result.code > returnCode) {
                        returnCode = result.code;
                    }
                    if (config.logFailedTests) {
                        System.out.println("TEST " + result.test.getName() + " FAILED");
                    }
                }
            }
        }
    } catch (IOException e) {
        e.printStackTrace();
    }
    return returnCode;
}

private static class TestExecutionResult {
    JUnitTest test;
    int code;
    boolean errorOccurred;
    boolean failureOccurred;
}

private static TestExecutionResult executeTestLine(String line, Configuration config) {
    TestExecutionResult result = new TestExecutionResult();
    StringTokenizer st = new StringTokenizer(line, ",");
    String testListSpec = st.nextToken();
    
    int colonIndex = testListSpec.indexOf(':');
    String testCaseName;
    String[] testMethodNames;
    
    if (colonIndex == -1) {
        testCaseName = testListSpec;
        testMethodNames = null;
    } else {
        testCaseName = testListSpec.substring(0, colonIndex);
        testMethodNames = JUnitTest.parseTestMethodNamesList(
            testListSpec.substring(colonIndex + 1).replace('+', ','));
    }
    
    result.test = new JUnitTest(testCaseName);
    result.test.setTodir(new File(st.nextToken()));
    result.test.setOutfile(st.nextToken());
    result.test.setProperties(config.props);
    
    result.code = launch(result.test, testMethodNames, config.haltError, config.stackfilter,
                        config.haltFail, config.showOut, config.outputToFormat,
                        config.logTestListenerEvents);
    
    result.errorOccurred = (result.code == ERRORS);
    result.failureOccurred = (result.code != SUCCESS);
    
    return result;
}

private static boolean shouldHalt(TestExecutionResult result, Configuration config) {
    return (result.errorOccurred && config.haltError) || 
           (result.failureOccurred && config.haltFail);
}