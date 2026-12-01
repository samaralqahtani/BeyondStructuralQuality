private static class RunnerOptions {
    private String[] methods;
    private boolean haltOnError;
    private boolean haltOnFailure;
    private boolean stackFilter = true;
    private boolean showOutput;
    private boolean outputToFormatters = true;
    private boolean logFailedTests = true;
    private boolean logTestListenerEvents;
    private final Properties properties = new Properties();
}

public static void main(String[] args) throws IOException {
    if (args.length == 0) {
        System.err.println("required argument TestClassName missing");
        System.exit(ERRORS);
        return;
    }

    String testSpecification = extractTestSpecification(args[0]);
    RunnerOptions options = parseOptions(args);
    overlaySystemProperties(options.properties);

    int returnCode;
    if (multipleTests) {
        returnCode = runMultipleTests(testSpecification, options);
    } else {
        returnCode = runSingleTest(testSpecification, options);
    }

    registerNonCrash();
    System.exit(returnCode);
}

private static String extractTestSpecification(String argument) {
    if (argument.startsWith(Constants.TESTSFILE)) {
        multipleTests = true;
        return argument.substring(Constants.TESTSFILE.length());
    }
    return argument;
}

private static RunnerOptions parseOptions(String[] args) throws IOException {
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
        options.haltOnError = getBooleanOption(argument,
                                                Constants.HALT_ON_ERROR);
    } else if (argument.startsWith(Constants.HALT_ON_FAILURE)) {
        options.haltOnFailure = getBooleanOption(argument,
                                                  Constants.HALT_ON_FAILURE);
    } else if (argument.startsWith(Constants.FILTERTRACE)) {
        options.stackFilter = getBooleanOption(argument,
                                                Constants.FILTERTRACE);
    } else if (argument.startsWith(Constants.CRASHFILE)) {
        crashFile = getOptionValue(argument, Constants.CRASHFILE);
        registerTestCase(Constants.BEFORE_FIRST_TEST);
    } else if (argument.startsWith(Constants.FORMATTER)) {
        createFormatter(argument);
    } else if (argument.startsWith(Constants.PROPSFILE)) {
        loadProperties(getOptionValue(argument, Constants.PROPSFILE),
                       options.properties);
    } else if (argument.startsWith(Constants.SHOWOUTPUT)) {
        options.showOutput = getBooleanOption(argument,
                                               Constants.SHOWOUTPUT);
    } else if (argument.startsWith(Constants.LOGTESTLISTENEREVENTS)) {
        options.logTestListenerEvents =
            getBooleanOption(argument, Constants.LOGTESTLISTENEREVENTS);
    } else if (argument.startsWith(Constants.OUTPUT_TO_FORMATTERS)) {
        options.outputToFormatters =
            getBooleanOption(argument, Constants.OUTPUT_TO_FORMATTERS);
    } else if (argument.startsWith(Constants.LOG_FAILED_TESTS)) {
        options.logFailedTests =
            getBooleanOption(argument, Constants.LOG_FAILED_TESTS);
    }
}

private static String[] parseMethodNames(String argument) {
    try {
        return JUnitTest.parseTestMethodNamesList(
            getOptionValue(argument, Constants.METHOD_NAMES));
    } catch (IllegalArgumentException ex) {
        System.err.println("Invalid specification of test method names: "
                           + argument);
        System.exit(ERRORS);
        return null;
    }
}

private static void createFormatter(String argument) {
    try {
        createAndStoreFormatter(
            getOptionValue(argument, Constants.FORMATTER));
    } catch (BuildException ex) {
        System.err.println(ex.getMessage());
        System.exit(ERRORS);
    }
}

private static String getOptionValue(String argument, String option) {
    return argument.substring(option.length());
}

private static boolean getBooleanOption(String argument, String option) {
    return Project.toBoolean(getOptionValue(argument, option));
}

private static void loadProperties(String fileName, Properties properties)
    throws IOException {

    FileInputStream input = new FileInputStream(fileName);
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

    return launch(test, options.methods, options.haltOnError,
                  options.stackFilter, options.haltOnFailure,
                  options.showOutput, options.outputToFormatters,
                  options.logTestListenerEvents);
}

private static int runMultipleTests(String fileName,
                                    RunnerOptions options) {
    BufferedReader reader = null;
    int returnCode = SUCCESS;

    try {
        reader = new BufferedReader(new java.io.FileReader(fileName));
        String line;
        while ((line = reader.readLine()) != null) {
            int code = runTestSpecification(line, options);
            returnCode = updateReturnCode(returnCode, code, options);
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
    String testListSpecification = tokens.nextToken();
    String testCaseName = getTestCaseName(testListSpecification);
    String[] testMethodNames =
        getTestMethodNames(testListSpecification);

    JUnitTest test = new JUnitTest(testCaseName);
    test.setTodir(new File(tokens.nextToken()));
    test.setOutfile(tokens.nextToken());
    test.setProperties(options.properties);

    int code = launch(test, testMethodNames, options.haltOnError,
                      options.stackFilter, options.haltOnFailure,
                      options.showOutput, options.outputToFormatters,
                      options.logTestListenerEvents);

    handleFailedTest(test, code, options);
    return code;
}

private static String getTestCaseName(String testListSpecification) {
    int colonIndex = testListSpecification.indexOf(':');
    if (colonIndex == -1) {
        return testListSpecification;
    }
    return testListSpecification.substring(0, colonIndex);
}

private static String[] getTestMethodNames(String testListSpecification) {
    int colonIndex = testListSpecification.indexOf(':');
    if (colonIndex == -1) {
        return null;
    }

    String methodNames =
        testListSpecification.substring(colonIndex + 1).replace('+', ',');
    return JUnitTest.parseTestMethodNamesList(methodNames);
}

private static void handleFailedTest(JUnitTest test, int code,
                                     RunnerOptions options)
    throws IOException {

    if (code == SUCCESS) {
        return;
    }

    boolean errorOccurred = code == ERRORS;
    boolean shouldHalt = (errorOccurred && options.haltOnError)
        || (options.haltOnFailure);

    if (shouldHalt) {
        registerNonCrash();
        System.exit(code);
        return;
    }

    if (options.logFailedTests) {
        System.out.println("TEST " + test.getName() + " FAILED");
    }
}

private static int updateReturnCode(int returnCode, int testCode,
                                    RunnerOptions options) {
    if (testCode == SUCCESS) {
        return returnCode;
    }

    if (testCode > returnCode) {
        return testCode;
    }
    return returnCode;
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