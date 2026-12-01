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
    validateArguments(args);

    RunnerOptions options = new RunnerOptions();
    configureTestSource(args);
    parseOptions(args, options);
    overlaySystemProperties(options.properties);

    int returnCode;
    if (multipleTests) {
        returnCode = runMultipleTests(args[0], options);
    } else {
        returnCode = runSingleTest(args[0], options);
    }

    registerNonCrash();
    System.exit(returnCode);
}

private static void validateArguments(String[] args) {
    if (args.length == 0) {
        System.err.println("required argument TestClassName missing");
        System.exit(ERRORS);
    }
}

private static void configureTestSource(String[] args) {
    if (args[0].startsWith(Constants.TESTSFILE)) {
        multipleTests = true;
        args[0] = args[0].substring(Constants.TESTSFILE.length());
    }
}

private static void parseOptions(String[] args, RunnerOptions options)
    throws IOException {
    for (int i = 1; i < args.length; i++) {
        parseOption(args[i], options);
    }
}

private static void parseOption(String argument, RunnerOptions options)
    throws IOException {
    if (argument.startsWith(Constants.METHOD_NAMES)) {
        options.methods = parseMethodNames(argument);
        return;
    }
    if (argument.startsWith(Constants.HALT_ON_ERROR)) {
        options.haltOnError = getBooleanValue(argument,
                                               Constants.HALT_ON_ERROR);
        return;
    }
    if (argument.startsWith(Constants.HALT_ON_FAILURE)) {
        options.haltOnFailure = getBooleanValue(argument,
                                                 Constants.HALT_ON_FAILURE);
        return;
    }
    if (argument.startsWith(Constants.FILTERTRACE)) {
        options.stackFilter = getBooleanValue(argument,
                                               Constants.FILTERTRACE);
        return;
    }
    if (argument.startsWith(Constants.CRASHFILE)) {
        crashFile = getValue(argument, Constants.CRASHFILE);
        registerTestCase(Constants.BEFORE_FIRST_TEST);
        return;
    }
    if (argument.startsWith(Constants.FORMATTER)) {
        configureFormatter(getValue(argument, Constants.FORMATTER));
        return;
    }
    if (argument.startsWith(Constants.PROPSFILE)) {
        loadProperties(getValue(argument, Constants.PROPSFILE),
                       options.properties);
        return;
    }
    if (argument.startsWith(Constants.SHOWOUTPUT)) {
        options.showOutput = getBooleanValue(argument, Constants.SHOWOUTPUT);
        return;
    }
    if (argument.startsWith(Constants.LOGTESTLISTENEREVENTS)) {
        options.logTestListenerEvents =
            getBooleanValue(argument, Constants.LOGTESTLISTENEREVENTS);
        return;
    }
    if (argument.startsWith(Constants.OUTPUT_TO_FORMATTERS)) {
        options.outputToFormatters =
            getBooleanValue(argument, Constants.OUTPUT_TO_FORMATTERS);
        return;
    }
    if (argument.startsWith(Constants.LOG_FAILED_TESTS)) {
        options.logFailedTests =
            getBooleanValue(argument, Constants.LOG_FAILED_TESTS);
    }
}

private static String[] parseMethodNames(String argument) {
    try {
        return JUnitTest.parseTestMethodNamesList(
            getValue(argument, Constants.METHOD_NAMES));
    } catch (IllegalArgumentException ex) {
        System.err.println(
            "Invalid specification of test method names: " + argument);
        System.exit(ERRORS);
        return null;
    }
}

private static boolean getBooleanValue(String argument, String prefix) {
    return Project.toBoolean(getValue(argument, prefix));
}

private static String getValue(String argument, String prefix) {
    return argument.substring(prefix.length());
}

private static void configureFormatter(String formatterSpecification) {
    try {
        createAndStoreFormatter(formatterSpecification);
    } catch (BuildException ex) {
        System.err.println(ex.getMessage());
        System.exit(ERRORS);
    }
}

private static void loadProperties(String fileName, Properties properties)
    throws IOException {
    FileInputStream input = null;
    try {
        input = new FileInputStream(fileName);
        properties.load(input);
    } finally {
        if (input != null) {
            input.close();
        }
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
                                    RunnerOptions options)
    throws IOException {
    BufferedReader reader = null;
    int returnCode = SUCCESS;

    try {
        reader = new BufferedReader(new java.io.FileReader(fileName));
        String line;
        while ((line = reader.readLine()) != null) {
            int code = runTestSpecification(line, options);
            returnCode = Math.max(returnCode, code);

            if (shouldHalt(code, options)) {
                registerNonCrash();
                System.exit(code);
            }
        }
    } catch (IOException ex) {
        ex.printStackTrace();
    } finally {
        closeReader(reader);
    }

    return returnCode;
}

private static int runTestSpecification(String line,
                                        RunnerOptions options) {
    StringTokenizer tokens = new StringTokenizer(line, ",");
    String testSpecification = tokens.nextToken();

    String testClassName = getTestClassName(testSpecification);
    String[] methodNames = getTestMethodNames(testSpecification);

    JUnitTest test = new JUnitTest(testClassName);
    test.setTodir(new File(tokens.nextToken()));
    test.setOutfile(tokens.nextToken());
    test.setProperties(options.properties);

    int code = launchTest(test, methodNames, options);
    if (code != SUCCESS && options.logFailedTests) {
        System.out.println("TEST " + test.getName() + " FAILED");
    }
    return code;
}

private static String getTestClassName(String testSpecification) {
    int colonIndex = testSpecification.indexOf(':');
    if (colonIndex == -1) {
        return testSpecification;
    }
    return testSpecification.substring(0, colonIndex);
}

private static String[] getTestMethodNames(String testSpecification) {
    int colonIndex = testSpecification.indexOf(':');
    if (colonIndex == -1) {
        return null;
    }

    String methodList = testSpecification.substring(colonIndex + 1)
        .replace('+', ',');
    return JUnitTest.parseTestMethodNamesList(methodList);
}

private static int launchTest(JUnitTest test, String[] methodNames,
                              RunnerOptions options) {
    return launch(test, methodNames,
                  options.haltOnError,
                  options.stackFilter,
                  options.haltOnFailure,
                  options.showOutput,
                  options.outputToFormatters,
                  options.logTestListenerEvents);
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