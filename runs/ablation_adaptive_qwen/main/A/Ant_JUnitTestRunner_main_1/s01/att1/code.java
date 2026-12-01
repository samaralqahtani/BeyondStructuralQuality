public static void main(String[] args) throws IOException {
    if (args.length == 0) {
        System.err.println("required argument TestClassName missing");
        System.exit(ERRORS);
    }

    TestConfiguration config = parseArguments(args);
    
    // Add/overlay system properties on the properties from the Ant project
    mergeSystemProperties(config.props);

    int returnCode = executeTests(args, config);
    
    registerNonCrash();
    System.exit(returnCode);
}

private static TestConfiguration parseArguments(String[] args) {
    TestConfiguration config = new TestConfiguration();
    
    if (args[0].startsWith(Constants.TESTSFILE)) {
        config.multipleTests = true;
        args[0] = args[0].substring(Constants.TESTSFILE.length());
    }

    for (int i = 1; i < args.length; i++) {
        processArgument(args[i], config);
    }
    
    return config;
}

private static void processArgument(String arg, TestConfiguration config) {
    try {
        if (arg.startsWith(Constants.METHOD_NAMES)) {
            String methodsList = arg.substring(Constants.METHOD_NAMES.length());
            config.methods = JUnitTest.parseTestMethodNamesList(methodsList);
        } else if (arg.startsWith(Constants.HALT_ON_ERROR)) {
            config.haltError = Project.toBoolean(arg.substring(Constants.HALT_ON_ERROR.length()));
        } else if (arg.startsWith(Constants.HALT_ON_FAILURE)) {
            config.haltFail = Project.toBoolean(arg.substring(Constants.HALT_ON_FAILURE.length()));
        } else if (arg.startsWith(Constants.FILTERTRACE)) {
            config.stackfilter = Project.toBoolean(arg.substring(Constants.FILTERTRACE.length()));
        } else if (arg.startsWith(Constants.CRASHFILE)) {
            crashFile = arg.substring(Constants.CRASHFILE.length());
            registerTestCase(Constants.BEFORE_FIRST_TEST);
        } else if (arg.startsWith(Constants.FORMATTER)) {
            createAndStoreFormatter(arg.substring(Constants.FORMATTER.length()));
        } else if (arg.startsWith(Constants.PROPSFILE)) {
            loadProperties(arg, config.props);
        } else if (arg.startsWith(Constants.SHOWOUTPUT)) {
            config.showOut = Project.toBoolean(arg.substring(Constants.SHOWOUTPUT.length()));
        } else if (arg.startsWith(Constants.LOGTESTLISTENEREVENTS)) {
            config.logTestListenerEvents = Project.toBoolean(
                arg.substring(Constants.LOGTESTLISTENEREVENTS.length()));
        } else if (arg.startsWith(Constants.OUTPUT_TO_FORMATTERS)) {
            config.outputToFormat = Project.toBoolean(
                arg.substring(Constants.OUTPUT_TO_FORMATTERS.length()));
        } else if (arg.startsWith(Constants.LOG_FAILED_TESTS)) {
            config.logFailedTests = Project.toBoolean(
                arg.substring(Constants.LOG_FAILED_TESTS.length()));
        }
    } catch (Exception ex) {
        handleArgumentError(arg, ex);
    }
}

private static void loadProperties(String arg, Properties props) throws IOException {
    String filename = arg.substring(Constants.PROPSFILE.length());
    try (FileInputStream in = new FileInputStream(filename)) {
        props.load(in);
    }
}

private static void handleArgumentError(String arg, Exception ex) {
    if (arg.startsWith(Constants.METHOD_NAMES) || arg.startsWith(Constants.FORMATTER)) {
        System.err.println(ex.getMessage());
        System.exit(ERRORS);
    } else {
        throw new RuntimeException(ex);
    }
}

private static void mergeSystemProperties(Properties props) {
    Hashtable<Object, Object> systemProps = System.getProperties();
    for (Enumeration<Object> e = systemProps.keys(); e.hasMoreElements();) {
        Object key = e.nextElement();
        props.put(key, systemProps.get(key));
    }
}

private static int executeTests(String[] args, TestConfiguration config) {
    if (config.multipleTests) {
        return executeMultipleTests(args, config);
    } else {
        JUnitTest t = new JUnitTest(args[0]);
        t.setProperties(config.props);
        return launch(t, config.methods, config.haltError, config.stackfilter, config.haltFail,
                      config.showOut, config.outputToFormat, config.logTestListenerEvents);
    }
}

private static int executeMultipleTests(String[] args, TestConfiguration config) {
    try (BufferedReader reader = new BufferedReader(new FileReader(args[0]))) {
        return processTestFile(reader, config);
    } catch (IOException e) {
        e.printStackTrace();
        return ERRORS;
    }
}

private static int processTestFile(BufferedReader reader, TestConfiguration config) throws IOException {
    int returnCode = SUCCESS;
    String line;
    
    while ((line = reader.readLine()) != null) {
        TestExecutionResult result = executeSingleTest(line, config);
        
        if (result.errorOccurred || result.failureOccurred) {
            if (shouldHalt(result, config)) {
                registerNonCrash();
                System.exit(result.code);
            } else {
                returnCode = Math.max(returnCode, result.code);
                if (config.logFailedTests) {
                    System.out.println("TEST " + result.testName + " FAILED");
                }
            }
        }
    }
    
    return returnCode;
}

private static TestExecutionResult executeSingleTest(String line, TestConfiguration config) throws IOException {
    StringTokenizer st = new StringTokenizer(line, ",");
    String testListSpec = st.nextToken();
    
    TestSpec testSpec = parseTestSpec(testListSpec);
    
    JUnitTest t = new JUnitTest(testSpec.testCaseName);
    t.setTodir(new File(st.nextToken()));
    t.setOutfile(st.nextToken());
    t.setProperties(config.props);
    
    int code = launch(t, testSpec.testMethodNames, config.haltError, config.stackfilter, 
                      config.haltFail, config.showOut, config.outputToFormat, 
                      config.logTestListenerEvents);
    
    return new TestExecutionResult(code, t.getName(), code == ERRORS, code != SUCCESS);
}

private static TestSpec parseTestSpec(String testListSpec) {
    int colonIndex = testListSpec.indexOf(':');
    if (colonIndex == -1) {
        return new TestSpec(testListSpec, null);
    } else {
        String testCaseName = testListSpec.substring(0, colonIndex);
        String[] testMethodNames = JUnitTest.parseTestMethodNamesList(
            testListSpec.substring(colonIndex + 1).replace('+', ','));
        return new TestSpec(testCaseName, testMethodNames);
    }
}

private static boolean shouldHalt(TestExecutionResult result, TestConfiguration config) {
    return (result.errorOccurred && config.haltError) || 
           (result.failureOccurred && config.haltFail);
}

// Helper classes
private static class TestConfiguration {
    String[] methods = null;
    boolean haltError = false;
    boolean haltFail = false;
    boolean stackfilter = true;
    Properties props = new Properties();
    boolean showOut = false;
    boolean outputToFormat = true;
    boolean logFailedTests = true;
    boolean logTestListenerEvents = false;
    boolean multipleTests = false;
}

private static class TestExecutionResult {
    final int code;
    final String testName;
    final boolean errorOccurred;
    final boolean failureOccurred;
    
    TestExecutionResult(int code, String testName, boolean errorOccurred, boolean failureOccurred) {
        this.code = code;
        this.testName = testName;
        this.errorOccurred = errorOccurred;
        this.failureOccurred = failureOccurred;
    }
}

private static class TestSpec {
    final String testCaseName;
    final String[] testMethodNames;
    
    TestSpec(String testCaseName, String[] testMethodNames) {
        this.testCaseName = testCaseName;
        this.testMethodNames = testMethodNames;
    }
}