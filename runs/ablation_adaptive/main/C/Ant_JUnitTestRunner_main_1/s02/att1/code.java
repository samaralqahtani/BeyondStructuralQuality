public static void main(String[] args) throws IOException {
    CommandLineArgs parsedArgs = parseCommandLineArgs(args);
    int returnCode = runTests(parsedArgs);
    registerNonCrash();
    System.exit(returnCode);
}

private static CommandLineArgs parseCommandLineArgs(String[] args) throws IOException {
    CommandLineArgs parsedArgs = new CommandLineArgs();

    if (args.length == 0) {
        System.err.println("required argument TestClassName missing");
        System.exit(ERRORS);
    }

    if (args[0].startsWith(Constants.TESTSFILE)) {
        parsedArgs.setMultipleTests(true);
        args[0] = args[0].substring(Constants.TESTSFILE.length());
    }

    for (int i = 1; i < args.length; i++) {
        parsedArgs.parseArg(args[i]);
    }

    // Add/overlay system properties on the properties from the Ant project
    Hashtable p = System.getProperties();
    for (Enumeration e = p.keys(); e.hasMoreElements();) {
        Object key = e.nextElement();
        parsedArgs.getProps().put(key, p.get(key));
    }

    return parsedArgs;
}

private static int runTests(CommandLineArgs parsedArgs) {
    int returnCode = SUCCESS;
    if (parsedArgs.isMultipleTests()) {
        returnCode = runMultipleTests(parsedArgs);
    } else {
        JUnitTest t = new JUnitTest(parsedArgs.getArgs()[0]);
        t.setProperties(parsedArgs.getProps());
        returnCode = launch(
            t, parsedArgs.getMethods(), parsedArgs.isHaltError(), parsedArgs.isStackfilter(), parsedArgs.isHaltFail(),
            parsedArgs.isShowOut(), parsedArgs.isOutputToFormat(), parsedArgs.isLogTestListenerEvents());
    }
    return returnCode;
}

private static int runMultipleTests(CommandLineArgs parsedArgs) {
    int returnCode = SUCCESS;
    try {
        returnCode = processTestCases(parsedArgs);
    } catch (IOException e) {
        e.printStackTrace();
    }
    return returnCode;
}

private static int processTestCases(CommandLineArgs parsedArgs) throws IOException {
    // logic for processing multiple test cases
}