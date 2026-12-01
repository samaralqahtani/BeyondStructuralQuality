public static void main(String[] args) throws IOException {
    CommandLineArgs commandLineArgs = parseCommandLineArgs(args);
    Properties props = loadProperties(args);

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

    commandLineArgs.setMultipleTests(args[0].startsWith(Constants.TESTSFILE));
    if (commandLineArgs.isMultipleTests()) {
        args[0] = args[0].substring(Constants.TESTSFILE.length());
    }

    for (int i = 1; i < args.length; i++) {
        commandLineArgs.parseArg(args[i]);
    }

    return commandLineArgs;
}

private static Properties loadProperties(String[] args) throws IOException {
    Properties props = new Properties();

    for (String arg : args) {
        if (arg.startsWith(Constants.PROPSFILE)) {
            FileInputStream in = new FileInputStream(arg.substring(Constants.PROPSFILE.length()));
            props.load(in);
            in.close();
        }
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
            int code = launchTest(t, testSpec.getTestMethodNames(), commandLineArgs);
            if (isTestFailed(code, commandLineArgs)) {
                if (isHaltOnFailure(code, commandLineArgs)) {
                    registerNonCrash();
                    System.exit(code);
                } else {
                    if (code > returnCode) {
                        returnCode = code;
                    }
                    if (commandLineArgs.isLogFailedTests()) {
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

private static int launchSingleTest(CommandLineArgs commandLineArgs, Properties props) {
    JUnitTest t = new JUnitTest(commandLineArgs.getTestClassName());
    t.setProperties(props);
    return launchTest(t, commandLineArgs.getMethods(), commandLineArgs);
}

private static int launchTest(JUnitTest t, String[] methods, CommandLineArgs commandLineArgs) {
    return launch(t, methods, commandLineArgs.isHaltOnError(), commandLineArgs.isStackfilter(), commandLineArgs.isHaltOnFailure(),
            commandLineArgs.isShowOut(), commandLineArgs.isOutputToFormat(), commandLineArgs.isLogTestListenerEvents());
}

private static boolean isTestFailed(int code, CommandLineArgs commandLineArgs) {
    return code == ERRORS || code != SUCCESS;
}

private static boolean isHaltOnFailure(int code, CommandLineArgs commandLineArgs) {
    return (code == ERRORS && commandLineArgs.isHaltOnError()) || (code != SUCCESS && commandLineArgs.isHaltOnFailure());
}