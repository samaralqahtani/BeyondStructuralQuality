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
        if (args[i].startsWith(Constants.METHOD_NAMES)) {
            try {
                String methodsList = args[i].substring(Constants.METHOD_NAMES.length());
                methods = JUnitTest.parseTestMethodNamesList(methodsList);
            } catch (IllegalArgumentException ex) {
                System.err.println("Invalid specification of test method names: " + args[i]);
                System.exit(ERRORS);
            }
        } else if (args[i].startsWith(Constants.HALT_ON_ERROR)) {
            haltError = Project.toBoolean(args[i].substring(Constants.HALT_ON_ERROR.length()));
        } else if (args[i].startsWith(Constants.HALT_ON_FAILURE)) {
            haltFail = Project.toBoolean(args[i].substring(Constants.HALT_ON_FAILURE.length()));
        } else if (args[i].startsWith(Constants.FILTERTRACE)) {
            stackfilter = Project.toBoolean(args[i].substring(Constants.FILTERTRACE.length()));
        } else if (args[i].startsWith(Constants.CRASHFILE)) {
            crashFile = args[i].substring(Constants.CRASHFILE.length());
            registerTestCase(Constants.BEFORE_FIRST_TEST);
        } else if (args[i].startsWith(Constants.FORMATTER)) {
            try {
                createAndStoreFormatter(args[i].substring(Constants.FORMATTER.length()));
            } catch (BuildException be) {
                System.err.println(be.getMessage());
                System.exit(ERRORS);
            }
        } else if (args[i].startsWith(Constants.PROPSFILE)) {
            FileInputStream in = new FileInputStream(args[i]
                                                     .substring(Constants.PROPSFILE.length()));
            props.load(in);
            in.close();
        } else if (args[i].startsWith(Constants.SHOWOUTPUT)) {
            showOut = Project.toBoolean(args[i].substring(Constants.SHOWOUTPUT.length()));
        } else if (args[i].startsWith(Constants.LOGTESTLISTENEREVENTS)) {
            logTestListenerEvents = Project.toBoolean(
                args[i].substring(Constants.LOGTESTLISTENEREVENTS.length()));
        } else if (args[i].startsWith(Constants.OUTPUT_TO_FORMATTERS)) {
            outputToFormat = Project.toBoolean(
                args[i].substring(Constants.OUTPUT_TO_FORMATTERS.length()));
        } else if (args[i].startsWith(Constants.LOG_FAILED_TESTS)) {
            logFailedTests = Project.toBoolean(
                args[i].substring(Constants.LOG_FAILED_TESTS.length()));
        }
    }

    // Add/overlay system properties on the properties from the Ant project
    Hashtable p = System.getProperties();
    Enumeration e = p.keys();
    while (e.hasMoreElements()) {
        Object key = e.nextElement();
        props.put(key, p.get(key));
    }

    int returnCode = SUCCESS;
    if (multipleTests) {
        returnCode = runMultipleTests(args, haltError, stackfilter, haltFail, showOut, 
                                     outputToFormat, logTestListenerEvents, props, logFailedTests);
    } else {
        JUnitTest t = new JUnitTest(args[0]);
        t.setProperties(props);
        returnCode = launch(
            t, methods, haltError, stackfilter, haltFail,
            showOut, outputToFormat, logTestListenerEvents);
    }

    registerNonCrash();
    System.exit(returnCode);
}

private static int runMultipleTests(String[] args, boolean haltError, boolean stackfilter,
                                   boolean haltFail, boolean showOut, boolean outputToFormat,
                                   boolean logTestListenerEvents, Properties props, 
                                   boolean logFailedTests) throws IOException {
    int returnCode = SUCCESS;
    BufferedReader reader = null;
    try {
        reader = new BufferedReader(new java.io.FileReader(args[0]));
        String line;
        while ((line = reader.readLine()) != null) {
            int code = processTestLine(line, haltError, stackfilter, haltFail, showOut,
                                      outputToFormat, logTestListenerEvents, props);
            boolean errorOccurred = (code == ERRORS);
            boolean failureOccurred = (code != SUCCESS);
            
            if (errorOccurred || failureOccurred) {
                if ((errorOccurred && haltError)
                    || (failureOccurred && haltFail)) {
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
    } catch (IOException e) {
        e.printStackTrace();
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

private static int processTestLine(String line, boolean haltError, boolean stackfilter,
                                  boolean haltFail, boolean showOut, boolean outputToFormat,
                                  boolean logTestListenerEvents, Properties props) throws IOException {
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
    t.setProperties(props);
    
    return launch(t, testMethodNames, haltError, stackfilter, haltFail,
                  showOut, outputToFormat, logTestListenerEvents);
}