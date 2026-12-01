private static class RunnerOptions {
    private String[] methods;
    private boolean haltOnError;
    private boolean haltOnFailure;
    private boolean filterTrace = true;
    private boolean showOutput;
    private boolean outputToFormatters = true;
    private boolean logFailedTests = true;
    private boolean logTestListenerEvents;
    private final Properties properties = new Properties();
}

private static class TestSpecification {
    private final String className;
    private final String[] methods;
    private final File destination;
    private final String outputFile;

    private TestSpecification(String className, String[] methods,
                              File destination, String outputFile) {
        this.className = className;
        this.methods = methods;
        this.destination = destination;
        this.outputFile = outputFile;
    }
}

public static void main(String[] args) throws IOException {
    validateArguments(args);
    configureTestMode(args);

    RunnerOptions options = parseOptions(args);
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

private static void configureTestMode(String[] args) {
    if (args[0].startsWith(Constants.TESTSFILE)) {
        multipleTests = true;
        args[0] = args[0].substring(Constants.TESTSFILE.length());
    }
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
        options.haltOnError = getBooleanValue(argument,
                                               Constants.HALT_ON_ERROR);
    } else if (argument.startsWith(Constants.HALT_ON_FAILURE)) {
        options.haltOnFailure = getBooleanValue(argument,
                                                 Constants.HALT_ON_FAILURE);
    } else if (argument.startsWith(Constants.FILTERTRACE)) {
        options.filterTrace = getBooleanValue(argument,
                                              Constants.FILTERTRACE);
    } else if (argument.startsWith(Constants.CRASHFILE)) {
        configureCrashFile(argument);
    } else if (argument.startsWith(Constants.FORMATTER)) {
        configureFormatter(argument);
    } else if (argument.startsWith(Constants.PROPSFILE)) {
        loadProperties(argument, options.properties);
    } else if (argument.startsWith(Constants.SHOWOUTPUT)) {
        options.showOutput = getBooleanValue(argument,
                                             Constants.SHOWOUTPUT);
    } else if (argument.startsWith(Constants.LOGTESTLISTENEREVENTS)) {
        options.logTestListenerEvents =
            getBooleanValue(argument, Constants.LOGTESTLISTENEREVENTS);
    } else if (argument.startsWith(Constants.OUTPUT_TO_FORMATTERS)) {
        options.outputToFormatters =
            getBooleanValue(argument, Constants.OUTPUT_TO_FORMATTERS);
    } else if (argument.startsWith(Constants.LOG_FAILED_TESTS)) {
        options.logFailedTests =
            getBooleanValue(argument, Constants.LOG_FAILED_TESTS);
    }
}

private static String[] parseMethodNames(String argument) {
    try {
        String value = argument.substring(Constants.METHOD_NAMES.length());
        return JUnitTest.parseTestMethodNamesList(value);
    } catch (IllegalArgumentException ex) {
        System.err.println("Invalid specification of test method names: "
                           + argument);
        System.exit(ERRORS);
        return null;
    }
}

private static boolean getBooleanValue(String argument, String prefix) {
    return Project.toBoolean(argument.substring(prefix.length()));
}

private static void configureCrashFile(String argument) {
    crashFile = argument.substring(Constants.CRASHFILE.length());
    registerTestCase(Constants.BEFORE_FIRST_TEST);
}

private static void configureFormatter(String argument) {
    try {
        createAndStoreFormatter(
            argument.substring(Constants.FORMATTER.length()));
    } catch (BuildException ex) {
        System.err.println(ex.getMessage());
        System.exit(ERRORS);
    }
}

private static void loadProperties(String argument, Properties properties)
    throws IOException {

    FileInputStream input = new FileInputStream(
        argument.substring(Constants.PROPSFILE.length()));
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

private static int runSingleTest(String className, RunnerOptions options) {
    JUnitTest test = new JUnitTest(className);
    test.setProperties(options.properties);
    return launchTest(test, options.methods, options);
}

private static int runMultipleTests(String fileName, RunnerOptions options)
    throws IOException {

    BufferedReader reader = null;
    int returnCode = SUCCESS;

    try {
        reader = new BufferedReader(new java.io.FileReader(fileName));
        String line;
        while ((line = reader.readLine()) != null) {
            TestSpecification specification = parseTestSpecification(line);
            JUnitTest test = createTest(specification, options.properties);
            int code = launchTest(test, specification.methods, options);

            if (code != SUCCESS) {
                haltIfRequested(code, options);
                returnCode = Math.max(returnCode, code);
                logFailure(test, options);
            }
        }
    } catch (IOException ex) {
        ex.printStackTrace();
    } finally {
        if (reader != null) {
            try {
                reader.close();
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }

    return returnCode;
}

private static TestSpecification parseTestSpecification(String line) {
    StringTokenizer tokens = new StringTokenizer(line, ",");
    String testList = tokens.nextToken();

    String className = testList;
    String[] testMethods = null;
    int colon = testList.indexOf(':');

    if (colon != -1) {
        className = testList.substring(0, colon);
        String methodList = testList.substring(colon + 1).replace('+', ',');
        testMethods = JUnitTest.parseTestMethodNamesList(methodList);
    }

    File destination = new File(tokens.nextToken());
    String outputFile = tokens.nextToken();
    return new TestSpecification(className, testMethods,
                                 destination, outputFile);
}

private static JUnitTest createTest(TestSpecification specification,
                                    Properties properties) {
    JUnitTest test = new JUnitTest(specification.className);
    test.setTodir(specification.destination);
    test.setOutfile(specification.outputFile);
    test.setProperties(properties);
    return test;
}

private static int launchTest(JUnitTest test, String[] testMethods,
                              RunnerOptions options) {
    return launch(test, testMethods,
                  options.haltOnError,
                  options.filterTrace,
                  options.haltOnFailure,
                  options.showOutput,
                  options.outputToFormatters,
                  options.logTestListenerEvents);
}

private static void haltIfRequested(int code, RunnerOptions options)
    throws IOException {

    boolean errorOccurred = code == ERRORS;
    boolean failureOccurred = code != SUCCESS;

    if ((errorOccurred && options.haltOnError)
        || (failureOccurred && options.haltOnFailure)) {
        registerNonCrash();
        System.exit(code);
    }
}

private static void logFailure(JUnitTest test, RunnerOptions options) {
    if (options.logFailedTests) {
        System.out.println("TEST " + test.getName() + " FAILED");
    }
}