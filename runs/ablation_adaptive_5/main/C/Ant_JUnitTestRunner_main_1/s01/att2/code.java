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
    validateArguments(args);

    String testTarget = configureTestTarget(args[0]);
    RunnerOptions options = parseRunnerOptions(args);
    overlaySystemProperties(options.properties);

    int returnCode;
    if (multipleTests) {
        returnCode = runTestsFromFile(testTarget, options);
    } else {
        returnCode = runSingleTest(testTarget, options);
    }

    registerNonCrash();
    System.exit(returnCode);
}

private static void validateArguments(String[] args) {
    if (args.length != 0) {
        return;
    }

    System.err.println("required argument TestClassName missing");
    System.exit(ERRORS);
}

private static String configureTestTarget(String argument) {
    if (!argument.startsWith(Constants.TESTSFILE)) {
        return argument;
    }

    multipleTests = true;
    return argument.substring(Constants.TESTSFILE.length());
}

private static RunnerOptions parseRunnerOptions(String[] args)
    throws IOException {

    RunnerOptions options = new RunnerOptions();
    for (int i = 1; i < args.length; i++) {
        parseRunnerOption(args[i], options);
    }
    return options;
}

private static void parseRunnerOption(String argument,
                                      RunnerOptions options)
    throws IOException {

    if (argument.startsWith(Constants.METHOD_NAMES)) {
        options.methods = parseMethodNames(argument);
        return;
    }
    if (argument.startsWith(Constants.HALT_ON_ERROR)) {
        options.haltOnError =
            parseBooleanOption(argument, Constants.HALT_ON_ERROR);
        return;
    }
    if (argument.startsWith(Constants.HALT_ON_FAILURE)) {
        options.haltOnFailure =
            parseBooleanOption(argument, Constants.HALT_ON_FAILURE);
        return;
    }
    if (argument.startsWith(Constants.FILTERTRACE)) {
        options.stackFilter =
            parseBooleanOption(argument, Constants.FILTERTRACE);
        return;
    }
    if (argument.startsWith(Constants.CRASHFILE)) {
        configureCrashFile(argument);
        return;
    }
    if (argument.startsWith(Constants.FORMATTER)) {
        configureFormatter(argument);
        return;
    }
    if (argument.startsWith(Constants.PROPSFILE)) {
        loadProperties(argument, options.properties);
        return;
    }
    if (argument.startsWith(Constants.SHOWOUTPUT)) {
        options.showOutput =
            parseBooleanOption(argument, Constants.SHOWOUTPUT);
        return;
    }
    if (argument.startsWith(Constants.LOGTESTLISTENEREVENTS)) {
        options.logTestListenerEvents = parseBooleanOption(
            argument, Constants.LOGTESTLISTENEREVENTS);
        return;
    }
    if (argument.startsWith(Constants.OUTPUT_TO_FORMATTERS)) {
        options.outputToFormatters = parseBooleanOption(
            argument, Constants.OUTPUT_TO_FORMATTERS);
        return;
    }
    if (argument.startsWith(Constants.LOG_FAILED_TESTS)) {
        options.logFailedTests = parseBooleanOption(
            argument, Constants.LOG_FAILED_TESTS);
    }
}

private static String[] parseMethodNames(String argument) {
    try {
        return JUnitTest.parseTestMethodNamesList(
            optionValue(argument, Constants.METHOD_NAMES));
    } catch (IllegalArgumentException ex) {
        System.err.println(
            "Invalid specification of test method names: " + argument);
        System.exit(ERRORS);
        return null;
    }
}

private static boolean parseBooleanOption(String argument,
                                          String prefix) {
    return Project.toBoolean(optionValue(argument, prefix));
}

private static String optionValue(String argument, String prefix) {
    return argument.substring(prefix.length());
}

private static void configureCrashFile(String argument) {
    crashFile = optionValue(argument, Constants.CRASHFILE);
    registerTestCase(Constants.BEFORE_FIRST_TEST);
}

private static void configureFormatter(String argument) {
    try {
        createAndStoreFormatter(
            optionValue(argument, Constants.FORMATTER));
    } catch (BuildException ex) {
        System.err.println(ex.getMessage());
        System.exit(ERRORS);
    }
}

private static void loadProperties(String argument,
                                   Properties properties)
    throws IOException {

    FileInputStream input = new FileInputStream(
        optionValue(argument, Constants.PROPSFILE));
    try {
        properties.load(input);
    } finally {
        input.close();
    }
}

private static void overlaySystemProperties(Properties properties) {
    Hashtable systemProperties = System.getProperties();
    for (Enumeration keys = systemProperties.keys();
         keys.hasMoreElements();) {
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

private static int runTestsFromFile(String fileName,
                                    RunnerOptions options) {
    BufferedReader reader = null;
    int returnCode = SUCCESS;

    try {
        reader = new BufferedReader(
            new java.io.FileReader(fileName));

        String specification;
        while ((specification = reader.readLine()) != null) {
            int code = runTestSpecification(specification, options);
            returnCode = greaterReturnCode(returnCode, code);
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

    StringTokenizer tokens =
        new StringTokenizer(specification, ",");
    String testListSpecification = tokens.nextToken();

    JUnitTest test = createTest(
        testListSpecification, tokens, options.properties);
    String[] methodNames =
        extractMethodNames(testListSpecification);

    int code = launchTest(test, methodNames, options);
    processTestResult(test, code, options);
    return code;
}

private static JUnitTest createTest(String testListSpecification,
                                    StringTokenizer tokens,
                                    Properties properties) {
    JUnitTest test =
        new JUnitTest(extractTestClassName(testListSpecification));
    test.setTodir(new File(tokens.nextToken()));
    test.setOutfile(tokens.nextToken());
    test.setProperties(properties);
    return test;
}

private static String extractTestClassName(
    String testListSpecification) {

    int colon = testListSpecification.indexOf(':');
    if (colon < 0) {
        return testListSpecification;
    }
    return testListSpecification.substring(0, colon);
}

private static String[] extractMethodNames(
    String testListSpecification) {

    int colon = testListSpecification.indexOf(':');
    if (colon < 0) {
        return null;
    }

    String methodNames = testListSpecification
        .substring(colon + 1)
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

private static void processTestResult(JUnitTest test,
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

private static boolean shouldHalt(int code,
                                  RunnerOptions options) {
    return (code == ERRORS && options.haltOnError)
        || options.haltOnFailure;
}

private static int greaterReturnCode(int currentCode,
                                     int testCode) {
    if (testCode > currentCode) {
        return testCode;
    }
    return currentCode;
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