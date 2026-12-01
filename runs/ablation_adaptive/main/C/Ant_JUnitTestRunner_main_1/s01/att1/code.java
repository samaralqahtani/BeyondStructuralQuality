public static void main(String[] args) throws IOException {
    CommandLineArgs commandLineArgs = parseCommandLineArgs(args);
    Properties props = loadProperties(commandLineArgs);

    int returnCode = SUCCESS;
    if (commandLineArgs.isMultipleTests()) {
        returnCode = handleMultipleTests(commandLineArgs, props);
    } else {
        returnCode = launchSingleTest(commandLineArgs, props);
    }

    registerNonCrash();
    System.exit(returnCode);
}

private static CommandLineArgs parseCommandLineArgs(String[] args) throws IOException {
    CommandLineArgs commandLineArgs = new CommandLineArgs();

    if (args.length == 0) {
        System.err.println("required argument TestClassName missing");
        System.exit(ERRORS);
    }

    if (args[0].startsWith(Constants.TESTSFILE)) {
        commandLineArgs.setMultipleTests(true);
        args[0] = args[0].substring(Constants.TESTSFILE.length());
    }

    for (int i = 1; i < args.length; i++) {
        commandLineArgs.parseArg(args[i]);
    }

    return commandLineArgs;
}

private static Properties loadProperties(CommandLineArgs commandLineArgs) throws IOException {
    Properties props = new Properties();

    if (commandLineArgs.getPropsFile() != null) {
        FileInputStream in = new FileInputStream(commandLineArgs.getPropsFile());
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

private static int handleMultipleTests(CommandLineArgs commandLineArgs, Properties props) {
    int returnCode = SUCCESS;
    try {
        BufferedReader reader = new BufferedReader(new FileReader(commandLineArgs.getTestClassName()));
        String line;
        while ((line = reader.readLine()) != null) {
            TestSpec testSpec = TestSpec.parse(line);
            JUnitTest t = new JUnitTest(testSpec.getTestCaseName());
            t.setTodir(new File(testSpec.getToDir()));
            t.setOutfile(testSpec.getOutFile());
            t.setProperties(props);
            int code = launch(t, testSpec.getTestMethodNames(), commandLineArgs.isHaltOnError(), commandLineArgs.isStackFilter(), commandLineArgs.isHaltOnFailure(),
                    commandLineArgs.isShowOutput(), commandLineArgs.isOutputToFormat(),
                    commandLineArgs.isLogTestListenerEvents());
            boolean errorOccurred = (code == ERRORS);
            boolean failureOccurred = (code != SUCCESS);
            if (errorOccurred || failureOccurred) {
                if ((errorOccurred && commandLineArgs.isHaltOnError())
                        || (failureOccurred && commandLineArgs.isHaltOnFailure())) {
                    registerNonCrash();
                    System.exit(code);
                } else {
                    if (code > returnCode) {
                        returnCode = code;
                    }
                    if (commandLineArgs.isLogFailedTests()) {
                        System.out.println("TEST " + t.getName()
                                + " FAILED");
                    }
                }
            }
        }
    } catch (IOException e) {
        e.printStackTrace();
    }
    return returnCode;
}

private static int launchSingleTest(CommandLineArgs commandLineArgs, Properties props) {
    JUnitTest t = new JUnitTest(commandLineArgs.getTestClassName());
    t.setProperties(props);
    return launch(
            t, commandLineArgs.getMethods(), commandLineArgs.isHaltOnError(), commandLineArgs.isStackFilter(), commandLineArgs.isHaltOnFailure(),
            commandLineArgs.isShowOutput(), commandLineArgs.isOutputToFormat(), commandLineArgs.isLogTestListenerEvents());
}