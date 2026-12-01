public static void main(String[] args) throws IOException {
    String[] methods = null;
    boolean haltError = false;
    boolean haltFail = false;
    boolean stackfilter = true;
    Properties props = new Properties();
    boolean showOut = false;
    boolean outputToFormat = true;
    boolean logFailedTests = true;
    boolean logTestListenerEvents = false;

    if (args.length == 0) {
        System.err.println("required argument TestClassName missing");
        System.exit(ERRORS);
    }

    if (args[0].startsWith(Constants.TESTSFILE)) {
        multipleTests = true;
        args[0] = args[0].substring(Constants.TESTSFILE.length());
    }

    for (int i = 1; i < args.length; i++) {
        String arg = args[i];
        if (arg.startsWith(Constants.METHOD_NAMES)) {
            try {
                String methodsList = arg.substring(Constants.METHOD_NAMES.length());
                methods = JUnitTest.parseTestMethodNamesList(methodsList);
            } catch (IllegalArgumentException ex) {
                System.err.println("Invalid specification of test method names: " + arg);
                System.exit(ERRORS);
            }
        } else if (arg.startsWith(Constants.HALT_ON_ERROR)) {
            haltError = Project.toBoolean(arg.substring(Constants.HALT_ON_ERROR.length()));
        } else if (arg.startsWith(Constants.HALT_ON_FAILURE)) {
            haltFail = Project.toBoolean(arg.substring(Constants.HALT_ON_FAILURE.length()));
        } else if (arg.startsWith(Constants.FILTERTRACE)) {
            stackfilter = Project.toBoolean(arg.substring(Constants.FILTERTRACE.length()));
        } else if (arg.startsWith(Constants.CRASHFILE)) {
            crashFile = arg.substring(Constants.CRASHFILE.length());
            registerTestCase(Constants.BEFORE_FIRST_TEST);
        } else if (arg.startsWith(Constants.FORMATTER)) {
            try {
                createAndStoreFormatter(arg.substring(Constants.FORMATTER.length()));
            } catch (BuildException be) {
                System.err.println(be.getMessage());
                System.exit(ERRORS);
            }
        } else if (arg.startsWith(Constants.PROPSFILE)) {
            FileInputStream in = new FileInputStream(arg.substring(Constants.PROPSFILE.length()));
            props.load(in);
            in.close();
        } else if (arg.startsWith(Constants.SHOWOUTPUT)) {
            showOut = Project.toBoolean(arg.substring(Constants.SHOWOUTPUT.length()));
        } else if (arg.startsWith(Constants.LOGTESTLISTENEREVENTS)) {
            logTestListenerEvents = Project.toBoolean(
                arg.substring(Constants.LOGTESTLISTENEREVENTS.length()));
        } else if (arg.startsWith(Constants.OUTPUT_TO_FORMATTERS)) {
            outputToFormat = Project.toBoolean(
                arg.substring(Constants.OUTPUT_TO_FORMATTERS.length()));
        } else if (arg.startsWith(Constants.LOG_FAILED_TESTS)) {
            logFailedTests = Project.toBoolean(
                arg.substring(Constants.LOG_FAILED_TESTS.length()));
        }
    }

    // Add/overlay system properties on the properties from the Ant project
    Hashtable p = System.getProperties();
    for (Enumeration e = p.keys(); e.hasMoreElements();) {
        Object key = e.nextElement();
        props.put(key, p.get(key));
    }

    int returnCode = SUCCESS;
    if (multipleTests) {
        returnCode = executeMultipleTests(args[0], props, haltError, haltFail, stackfilter, 
                                         showOut, outputToFormat, logTestListenerEvents, logFailedTests);
    } else {
        JUnitTest t = new JUnitTest(args[0]);
        t.setProperties(props);
        returnCode = launch(t, methods, haltError, stackfilter, haltFail,
                           showOut, outputToFormat, logTestListenerEvents);
    }

    registerNonCrash();
    System.exit(returnCode);
}

private static int executeMultipleTests(String fileName, Properties props, 
                                       boolean haltError, boolean haltFail, boolean stackfilter,
                                       boolean showOut, boolean outputToFormat, 
                                       boolean logTestListenerEvents, boolean logFailedTests) 
                                       throws IOException {
    int returnCode = SUCCESS;
    BufferedReader reader = null;
    try {
        reader = new BufferedReader(new java.io.FileReader(fileName));
        String line;
        while ((line = reader.readLine()) != null) {
            int code = executeTestLine(line, props, haltError, haltFail, stackfilter,
                                      showOut, outputToFormat, logTestListenerEvents);
            boolean errorOccurred = (code == ERRORS);
            boolean failureOccurred = (code != SUCCESS);
            
            if (errorOccurred || failureOccurred) {
                if ((errorOccurred && haltError) || (failureOccurred && haltFail)) {
                    registerNonCrash();
                    System.exit(code);
                } else {
                    if (code > returnCode) {
                        returnCode = code;
                    }
                    if (logFailedTests) {
                        System.out.println("TEST " + extractTestName(line) + " FAILED");
                    }
                }
            }
        }
    } finally {
        if (reader != null) {
            try {
                reader.close();
            } catch (IOException e) {
                // Ignore
            }
        }
    }
    return returnCode;
}

private static int executeTestLine(String line, Properties props,
                                 boolean haltError, boolean haltFail, boolean stackfilter,
                                 boolean showOut, boolean outputToFormat, 
                                 boolean logTestListenerEvents) throws IOException {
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
            testListSpec.substring(colonIndex + 1).replace('+', ','));
    }
    
    JUnitTest t = new JUnitTest(testCaseName);
    t.setTodir(new File(st.nextToken()));
    t.setOutfile(st.nextToken());
    t.setProperties(props);
    
    return launch(t, testMethodNames, haltError, stackfilter, haltFail,
                 showOut, outputToFormat, logTestListenerEvents);
}

private static String extractTestName(String line) {
    StringTokenizer st = new StringTokenizer(line, ",");
    String testListSpec = st.nextToken();
    int colonIndex = testListSpec.indexOf(':');
    if (colonIndex == -1) {
        return testListSpec;
    } else {
        return testListSpec.substring(0, colonIndex);
    }
}