public static void main(String[] args) throws IOException {
    if (args.length == 0) {
        System.err.println("required argument TestClassName missing");
        System.exit(ERRORS);
    }

    MainArguments mainArgs = parseArguments(args);
    
    // Add/overlay system properties on the properties from the Ant project
    Hashtable p = System.getProperties();
    for (Enumeration e = p.keys(); e.hasMoreElements();) {
        Object key = e.nextElement();
        mainArgs.props.put(key, p.get(key));
    }

    int returnCode = SUCCESS;
    if (multipleTests) {
        returnCode = runMultipleTests(args, mainArgs);
    } else {
        JUnitTest t = new JUnitTest(args[0]);
        t.setProperties(mainArgs.props);
        returnCode = launch(
            t, mainArgs.methods, mainArgs.haltError, mainArgs.stackfilter, mainArgs.haltFail,
            mainArgs.showOut, mainArgs.outputToFormat, mainArgs.logTestListenerEvents);
    }

    registerNonCrash();
    System.exit(returnCode);
}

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

private static MainArguments parseArguments(String[] args) throws IOException {
    MainArguments mainArgs = new MainArguments();

    if (args[0].startsWith(Constants.TESTSFILE)) {
        multipleTests = true;
        args[0] = args[0].substring(Constants.TESTSFILE.length());
    }

    for (int i = 1; i < args.length; i++) {
        if (args[i].startsWith(Constants.METHOD_NAMES)) {
            parseMethodNames(args, i, mainArgs);
        } else if (args[i].startsWith(Constants.HALT_ON_ERROR)) {
            mainArgs.haltError = Project.toBoolean(args[i].substring(Constants.HALT_ON_ERROR.length()));
        } else if (args[i].startsWith(Constants.HALT_ON_FAILURE)) {
            mainArgs.haltFail = Project.toBoolean(args[i].substring(Constants.HALT_ON_FAILURE.length()));
        } else if (args[i].startsWith(Constants.FILTERTRACE)) {
            mainArgs.stackfilter = Project.toBoolean(args[i].substring(Constants.FILTERTRACE.length()));
        } else if (args[i].startsWith(Constants.CRASHFILE)) {
            handleCrashFile(args, i);
        } else if (args[i].startsWith(Constants.FORMATTER)) {
            handleFormatter(args, i);
        } else if (args[i].startsWith(Constants.PROPSFILE)) {
            handlePropsFile(args, i, mainArgs);
        } else if (args[i].startsWith(Constants.SHOWOUTPUT)) {
            mainArgs.showOut = Project.toBoolean(args[i].substring(Constants.SHOWOUTPUT.length()));
        } else if (args[i].startsWith(Constants.LOGTESTLISTENEREVENTS)) {
            mainArgs.logTestListenerEvents = Project.toBoolean(
                args[i].substring(Constants.LOGTESTLISTENEREVENTS.length()));
        } else if (args[i].startsWith(Constants.OUTPUT_TO_FORMATTERS)) {
            mainArgs.outputToFormat = Project.toBoolean(
                args[i].substring(Constants.OUTPUT_TO_FORMATTERS.length()));
        } else if (args[i].startsWith(Constants.LOG_FAILED_TESTS)) {
            mainArgs.logFailedTests = Project.toBoolean(
                args[i].substring(Constants.LOG_FAILED_TESTS.length()));
        }
    }
    
    return mainArgs;
}

private static void parseMethodNames(String[] args, int i, MainArguments mainArgs) {
    try {
        String methodsList = args[i].substring(Constants.METHOD_NAMES.length());
        mainArgs.methods = JUnitTest.parseTestMethodNamesList(methodsList);
    } catch (IllegalArgumentException ex) {
        System.err.println("Invalid specification of test method names: " + args[i]);
        System.exit(ERRORS);
    }
}

private static void handleCrashFile(String[] args, int i) {
    crashFile = args[i].substring(Constants.CRASHFILE.length());
    registerTestCase(Constants.BEFORE_FIRST_TEST);
}

private static void handleFormatter(String[] args, int i) {
    try {
        createAndStoreFormatter(args[i].substring(Constants.FORMATTER.length()));
    } catch (BuildException be) {
        System.err.println(be.getMessage());
        System.exit(ERRORS);
    }
}

private static void handlePropsFile(String[] args, int i, MainArguments mainArgs) throws IOException {
    FileInputStream in = new FileInputStream(args[i].substring(Constants.PROPSFILE.length()));
    mainArgs.props.load(in);
    in.close();
}

private static int runMultipleTests(String[] args, MainArguments mainArgs) {
    int returnCode = SUCCESS;
    try {
        BufferedReader reader = new BufferedReader(new java.io.FileReader(args[0]));
        String line;
        while ((line = reader.readLine()) != null) {
            MultipleTestResult result = processTestLine(line, mainArgs);
            if (result.errorOccurred || result.failureOccurred) {
                if ((result.errorOccurred && mainArgs.haltError)
                    || (result.failureOccurred && mainArgs.haltFail)) {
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

private static class MultipleTestResult {
    JUnitTest test;
    int code;
    boolean errorOccurred;
    boolean failureOccurred;
    
    MultipleTestResult(JUnitTest test, int code, boolean errorOccurred, boolean failureOccurred) {
        this.test = test;
        this.code = code;
        this.errorOccurred = errorOccurred;
        this.failureOccurred = failureOccurred;
    }
}

private static MultipleTestResult processTestLine(String line, MainArguments mainArgs) throws IOException {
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
                                    testListSpec
                                    .substring(colonIndex + 1)
                                    .replace('+', ','));
    }
    
    JUnitTest t = new JUnitTest(testCaseName);
    t.setTodir(new File(st.nextToken()));
    t.setOutfile(st.nextToken());
    t.setProperties(mainArgs.props);
    
    int code = launch(t, testMethodNames, mainArgs.haltError, mainArgs.stackfilter, mainArgs.haltFail,
                      mainArgs.showOut, mainArgs.outputToFormat, mainArgs.logTestListenerEvents);
    
    boolean errorOccurred = (code == ERRORS);
    boolean failureOccurred = (code != SUCCESS);
    
    return new MultipleTestResult(t, code, errorOccurred, failureOccurred);
}