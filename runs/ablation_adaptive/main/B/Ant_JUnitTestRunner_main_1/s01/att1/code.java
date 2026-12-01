public static void main(String[] args) throws IOException {
    CommandLineArguments arguments = parseCommandLineArguments(args);
    Properties props = loadProperties(arguments);

    int returnCode = SUCCESS;
    if (arguments.isMultipleTests()) {
        returnCode = runMultipleTests(arguments, props);
    } else {
        returnCode = runSingleTest(arguments, props);
    }

    registerNonCrash();
    System.exit(returnCode);
}

private static CommandLineArguments parseCommandLineArguments(String[] args) {
    CommandLineArguments arguments = new CommandLineArguments();

    if (args.length == 0) {
        System.err.println("required argument TestClassName missing");
        System.exit(ERRORS);
    }

    if (args[0].startsWith(Constants.TESTSFILE)) {
        arguments.setMultipleTests(true);
        args[0] = args[0].substring(Constants.TESTSFILE.length());
    }

    for (int i = 1; i < args.length; i++) {
        arguments.parseArgument(args[i]);
    }

    return arguments;
}

private static Properties loadProperties(CommandLineArguments arguments) throws IOException {
    Properties props = new Properties();
    if (arguments.getPropsFile() != null) {
        FileInputStream in = new FileInputStream(arguments.getPropsFile());
        props.load(in);
        in.close();
    }

    // Add/overlay system properties on the properties from the Ant project
    Hashtable p = System.getProperties();
    for (Enumeration e = p.keys(); e.hasMoreElements();) {
        Object key = e.nextElement();
        props.put(key, p.get(key));
    }

    return props;
}

private static int runMultipleTests(CommandLineArguments arguments, Properties props) {
    int returnCode = SUCCESS;
    try {
        BufferedReader reader = new BufferedReader(new FileReader(arguments.getTestsFile()));
        String line = null;
        while ((line = reader.readLine()) != null) {
            TestSpecification testSpec = TestSpecification.parse(line);
            JUnitTest t = new JUnitTest(testSpec.getTestCaseName());
            t.setTodir(new File(testSpec.getToDir()));
            t.setOutfile(testSpec.getOutFile());
            t.setProperties(props);
            int code = launch(t, testSpec.getTestMethodNames(), arguments.isHaltOnError(), arguments.isStackFilter(),
                    arguments.isHaltOnFailure(), arguments.isShowOutput(), arguments.isOutputToFormat(),
                    arguments.isLogTestListenerEvents());
            if (testFailed(code)) {
                if ((isError(code) && arguments.isHaltOnError())
                        || (!isError(code) && arguments.isHaltOnFailure())) {
                    registerNonCrash();
                    System.exit(code);
                } else {
                    if (code > returnCode) {
                        returnCode = code;
                    }
                    if (arguments.isLogFailedTests()) {
                        System.out.println("TEST " + t.getName() + " FAILED");
                    }
                }
            }
        }
    } catch (IOException e) {
        e.printStackTrace();
    }
    return returnCode;
}

private static int runSingleTest(CommandLineArguments arguments, Properties props) {
    JUnitTest t = new JUnitTest(arguments.getTestClassName());
    t.setProperties(props);
    return launch(t, arguments.getMethods(), arguments.isHaltOnError(), arguments.isStackFilter(),
            arguments.isHaltOnFailure(), arguments.isShowOutput(), arguments.isOutputToFormat(),
            arguments.isLogTestListenerEvents());
}

private static boolean testFailed(int code) {
    return code == ERRORS || code != SUCCESS;
}

private static boolean isError(int code) {
    return code == ERRORS;
}