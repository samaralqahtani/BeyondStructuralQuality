private static final class RunnerConfiguration {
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

private static final class TestSpecification {
    private final JUnitTest test;
    private final String[] methods;

    private TestSpecification(JUnitTest test, String[] methods) {
        this.test = test;
        this.methods = methods;
    }
}

public static void main(String[] args) throws IOException {
    if (args.length == 0) {
        System.err.println("required argument TestClassName missing");
        System.exit(ERRORS);
        return;
    }

    configureTestSource(args);

    RunnerConfiguration configuration = parseArguments(args);
    overlaySystemProperties(configuration.properties);

    int returnCode;
    if (multipleTests) {
        returnCode = runMultipleTests(args[0], configuration);
    } else {
        returnCode = runSingleTest(args[0], configuration);
    }

    registerNonCrash();
    System.exit(returnCode);
}

private static void configureTestSource(String[] args) {
    if (args[0].startsWith(Constants.TESTSFILE)) {
        multipleTests = true;
        args[0] = args[0].substring(Constants.TESTSFILE.length());
    }
}

private static RunnerConfiguration parseArguments(String[] args)
    throws IOException {
    RunnerConfiguration configuration = new RunnerConfiguration();

    for (int i = 1; i < args.length; i++) {
        parseArgument(args[i], configuration);
    }

    return configuration;
}

private static void parseArgument(String argument,
                                  RunnerConfiguration configuration)
    throws IOException {
    if (argument.startsWith(Constants.METHOD_NAMES)) {
        configuration.methods = parseMethodNames(argument);
    } else if (argument.startsWith(Constants.HALT_ON_ERROR)) {
        configuration.haltOnError =
            getBooleanValue(argument, Constants.HALT_ON_ERROR);
    } else if (argument.startsWith(Constants.HALT_ON_FAILURE)) {
        configuration.haltOnFailure =
            getBooleanValue(argument, Constants.HALT_ON_FAILURE);
    } else if (argument.startsWith(Constants.FILTERTRACE)) {
        configuration.filterTrace =
            getBooleanValue(argument, Constants.FILTERTRACE);
    } else if (argument.startsWith(Constants.CRASHFILE)) {
        configureCrashFile(argument);
    } else if (argument.startsWith(Constants.FORMATTER)) {
        configureFormatter(argument);
    } else if (argument.startsWith(Constants.PROPSFILE)) {
        loadProperties(argument, configuration.properties);
    } else if (argument.startsWith(Constants.SHOWOUTPUT)) {
        configuration.showOutput =
            getBooleanValue(argument, Constants.SHOWOUTPUT);
    } else if (argument.startsWith(Constants.LOGTESTLISTENEREVENTS)) {
        configuration.logTestListenerEvents =
            getBooleanValue(argument, Constants.LOGTESTLISTENEREVENTS);
    } else if (argument.startsWith(Constants.OUTPUT_TO_FORMATTERS)) {
        configuration.outputToFormatters =
            getBooleanValue(argument, Constants.OUTPUT_TO_FORMATTERS);
    } else if (argument.startsWith(Constants.LOG_FAILED_TESTS)) {
        configuration.logFailedTests =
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
    FileInputStream input = null;
    try {
        String fileName = argument.substring(Constants.PROPSFILE.length());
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
    for (Enumeration keys = systemProperties.keys();
         keys.hasMoreElements();) {
        Object key = keys.nextElement();
        properties.put(key, systemProperties.get(key));
    }
}

private static int runSingleTest(String testClassName,
                                 RunnerConfiguration configuration) {
    JUnitTest test = new JUnitTest(testClassName);
    test.setProperties(configuration.properties);

    return launchTest(test, configuration.methods, configuration);
}

private static int runMultipleTests(String fileName,
                                    RunnerConfiguration configuration) {
    BufferedReader reader = null;
    try {
        reader = new BufferedReader(new java.io.FileReader(fileName));
        return runTestsFromReader(reader, configuration);
    } catch (IOException ex) {
        ex.printStackTrace();
        return SUCCESS;
    } finally {
        closeReader(reader);
    }
}

private static int runTestsFromReader(BufferedReader reader,
                                      RunnerConfiguration configuration)
    throws IOException {
    int returnCode = SUCCESS;
    String line;

    while ((line = reader.readLine()) != null) {
        TestSpecification specification =
            createTestSpecification(line, configuration.properties);
        int code = launchTest(specification.test, specification.methods,
                              configuration);

        if (code != SUCCESS) {
            returnCode = handleFailedTest(specification.test, code,
                                          returnCode, configuration);
        }
    }

    return returnCode;
}

private static TestSpecification createTestSpecification(
    String line, Properties properties) {
    StringTokenizer tokens = new StringTokenizer(line, ",");
    String testListSpecification = tokens.nextToken();
    int colonIndex = testListSpecification.indexOf(':');

    String testCaseName;
    String[] testMethodNames;

    if (colonIndex == -1) {
        testCaseName = testListSpecification;
        testMethodNames = null;
    } else {
        testCaseName = testListSpecification.substring(0, colonIndex);
        String methodList = testListSpecification.substring(colonIndex + 1);
        testMethodNames = JUnitTest.parseTestMethodNamesList(
            methodList.replace('+', ','));
    }

    JUnitTest test = new JUnitTest(testCaseName);
    test.setTodir(new File(tokens.nextToken()));
    test.setOutfile(tokens.nextToken());
    test.setProperties(properties);

    return new TestSpecification(test, testMethodNames);
}

private static int launchTest(JUnitTest test, String[] methods,
                              RunnerConfiguration configuration) {
    return launch(test, methods,
                  configuration.haltOnError,
                  configuration.filterTrace,
                  configuration.haltOnFailure,
                  configuration.showOutput,
                  configuration.outputToFormatters,
                  configuration.logTestListenerEvents);
}

private static int handleFailedTest(JUnitTest test, int code,
                                    int currentReturnCode,
                                    RunnerConfiguration configuration)
    throws IOException {
    if (mustHalt(code, configuration)) {
        registerNonCrash();
        System.exit(code);
    }

    if (configuration.logFailedTests) {
        System.out.println("TEST " + test.getName() + " FAILED");
    }

    return code > currentReturnCode ? code : currentReturnCode;
}

private static boolean mustHalt(int code,
                                RunnerConfiguration configuration) {
    return (code == ERRORS && configuration.haltOnError)
        || configuration.haltOnFailure;
}

private static void closeReader(BufferedReader reader) {
    if (reader != null) {
        try {
            reader.close();
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }
}