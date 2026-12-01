private static class RunnerOptions {
    private String[] methods;
    private boolean haltOnError;
    private boolean haltOnFailure;
    private boolean stackFilter = true;
    private boolean showOutput;
    private boolean outputToFormatters = true;
    private boolean logFailedTests = true;
    private boolean logTestListenerEvents;
    private Properties properties = new Properties();
}

public static void main(String[] args) throws IOException {
    if (args.length == 0) {
        System.err.println("required argument TestClassName missing");
        System.exit(ERRORS);
        return;
    }

    String testTarget = configureTestTarget(args[0]);
    RunnerOptions options = parseOptions(args);
    overlaySystemProperties(options.properties);

    int returnCode;
    if (multipleTests) {
        returnCode = runMultipleTests(testTarget, options);
    } else {
        returnCode = runSingleTest(testTarget, options);
    }

    registerNonCrash();
    System.exit(returnCode);
}

private static String configureTestTarget(String argument) {
    if (argument.startsWith(Constants.TESTSFILE)) {
        multipleTests = true;
        return argument.substring(Constants.TESTSFILE.length());
    }
    return argument;
}

private static RunnerOptions parseOptions(String[] args)
    throws IOException {
    RunnerOptions options = new RunnerOptions();

    for (int i = 1; i < args.length; i++) {
        parseOption(args[i], options);
    }
    return options;
}

private static void parseOption(String argument, RunnerOptions options)
    throws IOException {
    if (argument.startsWith(Constants.METHOD_NAMES)) {
        options.methods = parseMethodNames(argument);
    } else if (argument.startsWith(Constants.HALT_ON_ERROR)) {
        options.haltOnError = parseBoolean(argument,
                                           Constants.HALT_ON_ERROR);
    } else if (argument.startsWith(Constants.HALT_ON_FAILURE)) {
        options.haltOnFailure = parseBoolean(
            argument, Constants.HALT_ON_FAILURE);
    } else if (argument.startsWith(Constants.FILTERTRACE)) {
        options.stackFilter = parseBoolean(argument,
                                           Constants.FILTERTRACE);
    } else if (argument.startsWith(Constants.CRASHFILE)) {
        configureCrashFile(argument);
    } else if (argument.startsWith(Constants.FORMATTER)) {
        configureFormatter(argument);
    } else if (argument.startsWith(Constants.PROPSFILE)) {
        loadProperties(argument, options.properties);
    } else if (argument.startsWith(Constants.SHOWOUTPUT)) {
        options.showOutput = parseBoolean(argument,
                                          Constants.SHOWOUTPUT);
    } else if (argument.startsWith(Constants.LOGTESTLISTENEREVENTS)) {
        options.logTestListenerEvents = parseBoolean(
            argument, Constants.LOGTESTLISTENEREVENTS);
    } else if (argument.startsWith(Constants.OUTPUT_TO_FORMATTERS)) {
        options.outputToFormatters = parseBoolean(
            argument, Constants.OUTPUT_TO_FORMATTERS);
    } else if (argument.startsWith(Constants.LOG_FAILED_TESTS)) {
        options.logFailedTests = parseBoolean(
            argument, Constants.LOG_FAILED_TESTS);
    }
}

private static String[] parseMethodNames(String argument) {
    try {
        return JUnitTest.parseTestMethodNamesList(
            getOptionValue(argument, Constants.METHOD_NAMES));
    } catch (IllegalArgumentException ex) {
        System.err.println(
            "Invalid specification of test method names: " + argument);
        System.exit(ERRORS);
        return null;
    }
}

private static boolean parseBoolean(String argument, String prefix) {
    return Project.toBoolean(getOptionValue(argument, prefix));
}

private static String getOptionValue(String argument, String prefix) {
    return argument.substring(prefix.length());
}

private static void configureCrashFile(String argument) {
    crashFile = getOptionValue(argument, Constants.CRASHFILE);
    registerTestCase(Constants.BEFORE_FIRST_TEST);
}

private static void configureFormatter(String argument) {
    try {
        createAndStoreFormatter(
            getOptionValue(argument, Constants.FORMATTER));
    } catch (BuildException ex) {
        System.err.println(ex.getMessage());
        System.exit(ERRORS);
    }
}

private static void loadProperties(String argument,
                                   Properties properties)
    throws IOException {
    FileInputStream input = new FileInputStream(
        getOptionValue(argument, Constants.PROPSFILE));
    try {
        properties.load(input);
    } finally {
        input.close();
    }
}

private static void overlaySystemProperties(Properties properties) {
    Hashtable systemProperties = System.getProperties();
    Enumeration keys = systemProperties.keys();

    while (keys.hasMoreElements()) {
        Object key = keys.nextElement();
        properties.put(key, systemProperties.get(key));
    }
}

private static int runSingleTest(String testClassName,
                                 RunnerOptions options) {
    JUnitTest test = new JUnitTest(testClassName);
    test.setProperties(options.properties);
    return launchTest(test, options.methods, options);
}

private static int runMultipleTests(String fileName,
                                    RunnerOptions options) {
    BufferedReader reader = null;
    int returnCode = SUCCESS;

    try {
        reader = new BufferedReader(
            new java.io.FileReader(fileName));

        String line;
        while ((line = reader.readLine()) != null) {
            int code = runTestSpecification(line, options);
            if (code != SUCCESS && code > returnCode) {
                returnCode = code;
            }
        }
    } catch (IOException ex) {
        ex.printStackTrace();
    } finally {
        closeReader(reader);
    }

    return returnCode;
}

private static int runTestSpecification(String specification,
                                        RunnerOptions options)
    throws IOException {
    StringTokenizer tokens = new StringTokenizer(specification, ",");
    String testSpecification = tokens.nextToken();

    JUnitTest test = createTest(
        testSpecification, tokens, options.properties);
    String[] methodNames = extractMethodNames(testSpecification);
    int code = launchTest(test, methodNames, options);

    handleTestResult(test, code, options);
    return code;
}

private static JUnitTest createTest(String specification,
                                    StringTokenizer tokens,
                                    Properties properties) {
    JUnitTest test = new JUnitTest(extractTestClassName(specification));
    test.setTodir(new File(tokens.nextToken()));
    test.setOutfile(tokens.nextToken());
    test.setProperties(properties);
    return test;
}

private static String extractTestClassName(String specification) {
    int colonIndex = specification.indexOf(':');
    if (colonIndex == -1) {
        return specification;
    }
    return specification.substring(0, colonIndex);
}

private static String[] extractMethodNames(String specification) {
    int colonIndex = specification.indexOf(':');
    if (colonIndex == -1) {
        return null;
    }

    String methodNames = specification.substring(colonIndex + 1)
        .replace('+', ',');
    return JUnitTest.parseTestMethodNamesList(methodNames);
}

private static int launchTest(JUnitTest test,
                              String[] methodNames,
                              RunnerOptions options) {
    return launch(test, methodNames,
                  options.haltOnError,
                  options.stackFilter,
                  options.haltOnFailure,
                  options.showOutput,
                  options.outputToFormatters,
                  options.logTestListenerEvents);
}

private static void handleTestResult(JUnitTest test,
                                     int code,
                                     RunnerOptions options)
    throws IOException {
    if (code == SUCCESS) {
        return;
    }

    if (shouldHalt(code, options)) {
        registerNonCrash();
        System.exit(code);
        return;
    }

    if (options.logFailedTests) {
        System.out.println("TEST " + test.getName() + " FAILED");
    }
}

private static boolean shouldHalt(int code, RunnerOptions options) {
    boolean errorOccurred = code == ERRORS;
    boolean failureOccurred = code != SUCCESS;

    return (errorOccurred && options.haltOnError)
        || (failureOccurred && options.haltOnFailure);
}

private static void closeReader(BufferedReader reader) {
    if (reader == null) {
        return;
    }

    try {
        reader.close();
    } catch (IOException ex) {
        ex.printStackTrace();
    }
}