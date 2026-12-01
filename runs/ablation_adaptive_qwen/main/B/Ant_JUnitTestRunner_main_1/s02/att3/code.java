public static void main(String[] args) throws IOException {
    if (args.length == 0) {
        System.err.println("required argument TestClassName missing");
        System.exit(ERRORS);
    }

    MainArguments mainArgs = parseArguments(args);
    
    // Add/overlay system properties on the properties from the Ant project
    addSystemProperties(mainArgs.props);

    int returnCode = SUCCESS;
    if (multipleTests) {
        returnCode = runMultipleTests(args[0], mainArgs);
    } else {
        returnCode = runSingleTest(args[0], mainArgs);
    }

    registerNonCrash();
    System.exit(returnCode);
}

private static MainArguments parseArguments(String[] args) {
    MainArguments mainArgs = new MainArguments();
    
    if (args[0].startsWith(Constants.TESTSFILE)) {
        multipleTests = true;
        args[0] = args[0].substring(Constants.TESTSFILE.length());
    }

    for (int i = 1; i < args.length; i++) {
        parseArgument(args[i], mainArgs);
    }
    
    return mainArgs;
}

private static void parseArgument(String arg, MainArguments mainArgs) {
    if (arg.startsWith(Constants.METHOD_NAMES)) {
        parseMethodNames(arg, mainArgs);
    } else if (arg.startsWith(Constants.HALT_ON_ERROR)) {
        mainArgs.haltError = Project.toBoolean(arg.substring(Constants.HALT_ON_ERROR.length()));
    } else if (arg.startsWith(Constants.HALT_ON_FAILURE)) {
        mainArgs.haltFail = Project.toBoolean(arg.substring(Constants.HALT_ON_FAILURE.length()));
    } else if (arg.startsWith(Constants.FILTERTRACE)) {
        mainArgs.stackfilter = Project.toBoolean(arg.substring(Constants.FILTERTRACE.length()));
    } else if (arg.startsWith(Constants.CRASHFILE)) {
        handleCrashFile(arg);
    } else if (arg.startsWith(Constants.FORMATTER)) {
        handleFormatter(arg);
    } else if (arg.startsWith(Constants.PROPSFILE)) {
        handlePropsFile(arg, mainArgs);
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

private static void handlePropsFile(String arg, MainArguments mainArgs) {
    try {
        FileInputStream in = new FileInputStream(arg.substring(Constants.PROPSFILE.length()));
        mainArgs.props.load(in);
        in.close();
    } catch (IOException e) {
        System.err.println("Error loading properties file: " + e.getMessage());
        System.exit(ERRORS);
    }
}

private static void addSystemProperties(Properties props) {
    Hashtable p = System.getProperties();
    for (Enumeration e = p.keys(); e.hasMoreElements();) {
        Object key = e.nextElement();
        props.put(key, p.get(key));
    }
}

private static int runMultipleTests(String fileName, MainArguments mainArgs) {
    int returnCode = SUCCESS;
    try {
        BufferedReader reader = new BufferedReader(new java.io.FileReader(fileName));
        String line;
        while ((line = reader.readLine()) != null) {
            MultipleTestResult result = runTestFromLine(line, mainArgs);
            if (result.errorOccurred || result.failureOccurred) {
                if (shouldHalt(result, mainArgs)) {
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

private static MultipleTestResult runTestFromLine(String line, MainArguments mainArgs) {
    StringTokenizer st = new StringTokenizer(line, ",");
    String testListSpec = st.nextToken();
    
    TestSpec testSpec = parseTestSpec(testListSpec);
    JUnitTest t = new JUnitTest(testSpec.testCaseName);
    t.setTodir(new File(st.nextToken()));
    t.setOutfile(st.nextToken());
    t.setProperties(mainArgs.props);
    
    int code = launch(t, testSpec.testMethodNames, mainArgs.haltError, 
                      mainArgs.stackfilter, mainArgs.haltFail,
                      mainArgs.showOut, mainArgs.outputToFormat,
                      mainArgs.logTestListenerEvents);
    
    MultipleTestResult result = new MultipleTestResult();
    result.test = t;
    result.code = code;
    result.errorOccurred = (code == ERRORS);
    result.failureOccurred = (code != SUCCESS);
    
    return result;
}

private static TestSpec parseTestSpec(String testListSpec) {
    TestSpec spec = new TestSpec();
    int colonIndex = testListSpec.indexOf(':');
    if (colonIndex == -1) {
        spec.testCaseName = testListSpec;
        spec.testMethodNames = null;
    } else {
        spec.testCaseName = testListSpec.substring(0, colonIndex);
        spec.testMethodNames = JUnitTest.parseTestMethodNamesList(
            testListSpec.substring(colonIndex + 1).replace('+', ','));
    }
    return spec;
}

private static boolean shouldHalt(MultipleTestResult result, MainArguments mainArgs) {
    return (result.errorOccurred && mainArgs.haltError) || 
           (result.failureOccurred && mainArgs.haltFail);
}

private static int runSingleTest(String testName, MainArguments mainArgs) {
    JUnitTest t = new JUnitTest(testName);
    t.setProperties(mainArgs.props);
    return launch(t, mainArgs.methods, mainArgs.haltError, mainArgs.stackfilter, 
                  mainArgs.haltFail, mainArgs.showOut, mainArgs.outputToFormat, 
                  mainArgs.logTestListenerEvents);
}

// Helper classes to reduce parameter passing and improve readability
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

private static class MultipleTestResult {
    JUnitTest test;
    int code = 0;
    boolean errorOccurred = false;
    boolean failureOccurred = false;
}

private static class TestSpec {
    String testCaseName;
    String[] testMethodNames;
}