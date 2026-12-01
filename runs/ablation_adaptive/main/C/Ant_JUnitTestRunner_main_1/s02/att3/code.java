public static void main(String[] args) throws IOException {
    if (args.length == 0) {
        System.err.println("required argument TestClassName missing");
        System.exit(ERRORS);
    }

    boolean multipleTests = false;
    if (args[0].startsWith(Constants.TESTSFILE)) {
        multipleTests = true;
        args[0] = args[0].substring(Constants.TESTSFILE.length());
    }

    CommandLineArgs parsedArgs = new CommandLineArgs();
    for (int i = 1; i < args.length; i++) {
        parsedArgs.parseArg(args[i]);
    }

    // Add/overlay system properties on the properties from the Ant project
    Hashtable p = System.getProperties();
    for (Enumeration e = p.keys(); e.hasMoreElements();) {
        Object key = e.nextElement();
        parsedArgs.getProps().put(key, p.get(key));
    }

    int returnCode = SUCCESS;
    if (multipleTests) {
        returnCode = processMultipleTests(args[0], parsedArgs);
    } else {
        JUnitTest t = new JUnitTest(args[0]);
        t.setProperties(parsedArgs.getProps());
        returnCode = launch(
            t, parsedArgs.getMethods(), parsedArgs.isHaltError(), parsedArgs.isStackfilter(), parsedArgs.isHaltFail(),
            parsedArgs.isShowOut(), parsedArgs.isOutputToFormat(), parsedArgs.isLogTestListenerEvents());
    }

    registerNonCrash();
    System.exit(returnCode);
}

private static int processMultipleTests(String arg, CommandLineArgs parsedArgs) throws IOException {
    int returnCode = SUCCESS;
    BufferedReader reader = new BufferedReader(new FileReader(arg));
    String line;
    while ((line = reader.readLine()) != null) {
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
                    testListSpec
                            .substring(colonIndex + 1)
                            .replace('+', ','));
        }
        JUnitTest t = new JUnitTest(testCaseName);
        t.setTodir(new File(st.nextToken()));
        t.setOutfile(st.nextToken());
        t.setProperties(parsedArgs.getProps());
        int code = launch(t, testMethodNames, parsedArgs.isHaltError(), parsedArgs.isStackfilter(), parsedArgs.isHaltFail(),
                parsedArgs.isShowOut(), parsedArgs.isOutputToFormat(),
                parsedArgs.isLogTestListenerEvents());
        boolean errorOccurred = (code == ERRORS);
        boolean failureOccurred = (code != SUCCESS);
        if (errorOccurred || failureOccurred) {
            if ((errorOccurred && parsedArgs.isHaltError())
                    || (failureOccurred && parsedArgs.isHaltFail())) {
                registerNonCrash();
                System.exit(code);
            } else {
                if (code > returnCode) {
                    returnCode = code;
                }
                if (parsedArgs.isLogFailedTests()) {
                    System.out.println("TEST " + t.getName()
                            + " FAILED");
                }
            }
        }
    }
    reader.close();
    return returnCode;
}