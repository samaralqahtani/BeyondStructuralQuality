public static void main(String[] args) throws IOException {
    validateArguments(args);

    RunnerOptions options = parseOptions(args);
    Properties properties = loadProperties(options.propertiesFile);
    properties.putAll(System.getProperties());

    int returnCode = multipleTests
        ? runMultipleTests(args[0], properties, options)
        : runSingleTest(args[0], properties, options);

    registerNonCrash();
    System.exit(returnCode);
}

private static void validateArguments(String[] args) {
    if (args.length == 0) {
        exitWithError("required argument TestClassName missing");
    }

    if (args[0].startsWith(Constants.TESTSFILE)) {
        multipleTests = true;
        args[0] = args[0].substring(Constants.TESTSFILE.length());
    }
}

private static RunnerOptions parseOptions(String[] args) {
    RunnerOptions options = new RunnerOptions();

    for (int i = 1; i < args.length; i++) {
        parseOption(args[i], options);
    }

    return options;
}

private static void parseOption(String argument, RunnerOptions options) {
    if (argument.startsWith(Constants.METHOD_NAMES)) {
        options.methods = parseMethodNames(argument);
    } else if (argument.startsWith(Constants.HALT_ON_ERROR)) {
        options.haltError = booleanValue(argument, Constants.HALT_ON_ERROR);
    } else if (argument.startsWith(Constants.HALT_ON_FAILURE)) {
        options.haltFailure = booleanValue(argument, Constants.HALT_ON_FAILURE);
    } else if (argument.startsWith(Constants.FILTERTRACE)) {
        options.stackFilter = booleanValue(argument, Constants.FILTERTRACE);
    } else if (argument.startsWith(Constants.CRASHFILE)) {
        configureCrashFile(argument);
    } else if (argument.startsWith(Constants.FORMATTER)) {
        configureFormatter(argument);
    } else if (argument.startsWith(Constants.PROPSFILE)) {
        options.propertiesFile = valueAfter(argument, Constants.PROPSFILE);
    } else if (argument.startsWith(Constants.SHOWOUTPUT)) {
        options.showOutput = booleanValue(argument, Constants.SHOWOUTPUT);
    } else if (argument.startsWith(Constants.LOGTESTLISTENEREVENTS)) {
        options.logTestListenerEvents =
            booleanValue(argument, Constants.LOGTESTLISTENEREVENTS);
    } else if (argument.startsWith(Constants.OUTPUT_TO_FORMATTERS)) {
        options.outputToFormatters =
            booleanValue(argument, Constants.OUTPUT_TO_FORMATTERS);
    } else if (argument.startsWith(Constants.LOG_FAILED_TESTS)) {
        options.logFailedTests =
            booleanValue(argument, Constants.LOG_FAILED_TESTS);
    }
}

private static String[] parseMethodNames(String argument) {
    try {
        return JUnitTest.parseTestMethodNamesList(
            valueAfter(argument, Constants.METHOD_NAMES));
    } catch (IllegalArgumentException ex) {
        exitWithError("Invalid specification of test method names: " + argument);
        return null;
    }
}

private static void configureCrashFile(String argument) {
    crashFile = valueAfter(argument, Constants.CRASHFILE);
    registerTestCase(Constants.BEFORE_FIRST_TEST);
}

private static void configureFormatter(String argument) {
    try {
        createAndStoreFormatter(valueAfter(argument, Constants.FORMATTER));
    } catch (BuildException ex) {
        exitWithError(ex.getMessage());
    }
}

private static boolean booleanValue(String argument, String prefix) {
    return Project.toBoolean(valueAfter(argument, prefix));
}

private static String valueAfter(String argument, String prefix) {
    return argument.substring(prefix.length());
}

private static Properties loadProperties(String propertiesFile) throws IOException {
    Properties properties = new Properties();

    if (propertiesFile == null) {
        return properties;
    }

    try (FileInputStream input = new FileInputStream(propertiesFile)) {
        properties.load(input);
    }

    return properties;
}

private static int runSingleTest(
    String testClassName,
    Properties properties,
    RunnerOptions options) {

    JUnitTest test = new JUnitTest(testClassName);
    test.setProperties(properties);
    return launchTest(test, options.methods, options);
}

private static int runMultipleTests(
    String testsFile,
    Properties properties,
    RunnerOptions options) {

    int returnCode = SUCCESS;

    try (java.io.BufferedReader reader =
             new java.io.BufferedReader(new java.io.FileReader(testsFile))) {
        String line;
        while ((line = reader.readLine()) != null) {
            TestSpecification specification = parseTestSpecification(line);
            JUnitTest test = createTest(specification, properties);
            int code = launchTest(test, specification.methodNames, options);

            if (code == SUCCESS) {
                continue;
            }

            if (shouldHalt(code, options)) {
                registerNonCrash();
                System.exit(code);
            }

            returnCode = Math.max(returnCode, code);
            logFailure(test, options);
        }
    } catch (IOException ex) {
        ex.printStackTrace();
    }

    return returnCode;
}

private static TestSpecification parseTestSpecification(String line) {
    StringTokenizer tokens = new StringTokenizer(line, ",");
    String testListSpecification = tokens.nextToken();

    String testClassName = testListSpecification;
    String[] methodNames = null;
    int colonIndex = testListSpecification.indexOf(':');

    if (colonIndex >= 0) {
        testClassName = testListSpecification.substring(0, colonIndex);
        methodNames = JUnitTest.parseTestMethodNamesList(
            testListSpecification.substring(colonIndex + 1).replace('+', ','));
    }

    return new TestSpecification(
        testClassName,
        methodNames,
        tokens.nextToken(),
        tokens.nextToken());
}

private static JUnitTest createTest(
    TestSpecification specification,
    Properties properties) {

    JUnitTest test = new JUnitTest(specification.testClassName);
    test.setTodir(new File(specification.outputDirectory));
    test.setOutfile(specification.outputFile);
    test.setProperties(properties);
    return test;
}

private static int launchTest(
    JUnitTest test,
    String[] methodNames,
    RunnerOptions options) {

    return launch(
        test,
        methodNames,
        options.haltError,
        options.stackFilter,
        options.haltFailure,
        options.showOutput,
        options.outputToFormatters,
        options.logTestListenerEvents);
}

private static boolean shouldHalt(int code, RunnerOptions options) {
    return code == ERRORS
        ? options.haltError || options.haltFailure
        : options.haltFailure;
}

private static void logFailure(JUnitTest test, RunnerOptions options) {
    if (options.logFailedTests) {
        System.out.println("TEST " + test.getName() + " FAILED");
    }
}

private static void exitWithError(String message) {
    System.err.println(message);
    System.exit(ERRORS);
}

private static final class RunnerOptions {
    private String[] methods;
    private String propertiesFile;
    private boolean haltError;
    private boolean haltFailure;
    private boolean stackFilter = true;
    private boolean showOutput;
    private boolean outputToFormatters = true;
    private boolean logFailedTests = true;
    private boolean logTestListenerEvents;
}

private static final class TestSpecification {
    private final String testClassName;
    private final String[] methodNames;
    private final String outputDirectory;
    private final String outputFile;

    private TestSpecification(
        String testClassName,
        String[] methodNames,
        String outputDirectory,
        String outputFile) {

        this.testClassName = testClassName;
        this.methodNames = methodNames;
        this.outputDirectory = outputDirectory;
        this.outputFile = outputFile;
    }
}