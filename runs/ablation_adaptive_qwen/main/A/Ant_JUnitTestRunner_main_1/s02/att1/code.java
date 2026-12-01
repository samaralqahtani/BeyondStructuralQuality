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
        parseArgument(args[i], config);
    }
    
    return config;
}

private static void parseArgument(String arg, TestConfiguration config) {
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
    } catch (IllegalArgumentException | BuildException ex) {
        System.err.println("Invalid specification: " + arg);
        System.exit(ERRORS);
    }
}

private static void loadProperties(String arg, Properties props) throws IOException {
    String filename = arg.substring(Constants.PROPSFILE.length());
    try (FileInputStream in = new FileInputStream(filename)) {
        props.load(in);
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
        return executeSingleTest(args, config);
    }
}

private static int executeMultipleTests(String[] args, TestConfiguration config) {
    int returnCode = SUCCESS;
    
    try (BufferedReader reader = new BufferedReader(new FileReader(args[0]))) {
        String line;
        while ((line = reader.readLine()) != null) {
            TestResult result = executeTestFromLine(line, config);
            
            if (result.errorOccurred || result.failureOccurred) {
                if (shouldHalt(result, config)) {
                    registerNonCrash();
                    System.exit(result.code);
                } else {
                    returnCode = Math.max(returnCode, result.code);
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

private static TestResult executeTestFromLine(String line, TestConfiguration config) {
    StringTokenizer st = new StringTokenizer(line, ",");
    String testListSpec = st.nextToken();
    
    TestSpec spec = parseTestSpec(testListSpec);
    JUnitTest test = createTestFromSpec(spec, st);
    test.setProperties(config.props);
    
    int code = launch(test, spec.methodNames, config.haltError, config.stackfilter, 
                      config.haltFail, config.showOut, config.outputToFormat,
                      config.logTestListenerEvents);
    
    return new TestResult(test, code, code == ERRORS, code != SUCCESS);
}

private static TestSpec parseTestSpec(String testListSpec) {
    int colonIndex = testListSpec.indexOf(':');
    if (colonIndex == -1) {
        return new TestSpec(testListSpec, null);
    } else {
        String testCaseName = testListSpec.substring(0, colonIndex);
        String[] methodNames = JUnitTest.parseTestMethodNamesList(
            testListSpec.substring(colonIndex + 1).replace('+', ','));
        return new TestSpec(testCaseName, methodNames);
    }
}

private static JUnitTest createTestFromSpec(TestSpec spec, StringTokenizer st) {
    JUnitTest test = new JUnitTest(spec.testCaseName);
    test.setTodir(new File(st.nextToken()));
    test.setOutfile(st.nextToken());
    return test;
}

private static boolean shouldHalt(TestResult result, TestConfiguration config) {
    return (result.errorOccurred && config.haltError) || 
           (result.failureOccurred && config.haltFail);
}

private static int executeSingleTest(String[] args, TestConfiguration config) {
    JUnitTest test = new JUnitTest(args[0]);
    test.setProperties(config.props);
    return launch(test, config.methods, config.haltError, config.stackfilter, 
                  config.haltFail, config.showOut, config.outputToFormat,
                  config.logTestListenerEvents);
}

// Helper classes to encapsulate configuration and results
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

private static class TestResult {
    final JUnitTest test;
    final int code;
    final boolean errorOccurred;
    final boolean failureOccurred;
    
    TestResult(JUnitTest test, int code, boolean errorOccurred, boolean failureOccurred) {
        this.test = test;
        this.code = code;
        this.errorOccurred = errorOccurred;
        this.failureOccurred = failureOccurred;
    }
}

private static class TestSpec {
    final String testCaseName;
    final String[] methodNames;
    
    TestSpec(String testCaseName, String[] methodNames) {
        this.testCaseName = testCaseName;
        this.methodNames = methodNames;
    }
}