public static void main(String[] args) throws IOException {
    if (args.length == 0) {
        System.err.println("required argument TestClassName missing");
        System.exit(ERRORS);
        return;
    }

    RunnerOptions options = new RunnerOptions();
    String testTarget = configureTestTarget(args[0], options);

    if (!parseArguments(args, options)) {
        return;
    }

    options.properties.putAll(System.getProperties());

    int returnCode = options.multipleTests
        ? runMultipleTests(testTarget, options)
        : runSingleTest(testTarget, options);

    registerNonCrash();
    System.exit(returnCode);
}

private static String configureTestTarget(String argument, RunnerOptions options) {
    if (!argument.startsWith(Constants.TESTSFILE)) {
        return argument;
    }

    options.multipleTests = true;
    multipleTests = true;
    return argument.substring(Constants.TESTSFILE.length());
}

private static boolean parseArguments(String[] args, RunnerOptions options)
        throws IOException {
    for (int i = 1; i < args.length; i++) {
        if (!parseArgument(args[i], options)) {
            return false;
        }
    }
    return true;
}

private static boolean parseArgument(String argument, RunnerOptions options)
        throws IOException {
    if (argument.startsWith(Constants.METHOD_NAMES)) {
        return parseMethodNames(argument, options);
    }
    if (argument.startsWith(Constants.HALT_ON_ERROR)) {
        options.haltOnError = booleanValue(argument, Constants.HALT_ON_ERROR);
    } else if (argument.startsWith(Constants.HALT_ON_FAILURE)) {
        options.haltOnFailure = booleanValue(argument, Constants.HALT_ON_FAILURE);
    } else if (argument.startsWith(Constants.FILTERTRACE)) {
        options.filterStackTrace = booleanValue(argument, Constants.FILTERTRACE);
    } else if (argument.startsWith(Constants.CRASHFILE)) {
        configureCrashFile(argument);
    } else if (argument.startsWith(Constants.FORMATTER)) {
        return configureFormatter(argument);
    } else if (argument.startsWith(Constants.PROPSFILE)) {
        loadProperties(argument, options.properties);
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
    return true;
}

private static boolean parseMethodNames(
        String argument, RunnerOptions options) {
    try {
        String value = argument.substring(Constants.METHOD_NAMES.length());
        options.methodNames = JUnitTest.parseTestMethodNamesList(value);
        return true;
    } catch (IllegalArgumentException ex) {
        System.err.println(
            "Invalid specification of test method names: " + argument);
        System.exit(ERRORS);
        return false;
    }
}

private static boolean configureFormatter(String argument) {
    try {
        createAndStoreFormatter(
            argument.substring(Constants.FORMATTER.length()));
        return true;
    } catch (BuildException ex) {
        System.err.println(ex.getMessage());
        System.exit(ERRORS);
        return false;
    }
}

private static void configureCrashFile(String argument) {
    crashFile = argument.substring(Constants.CRASHFILE.length());
    registerTestCase(Constants.BEFORE_FIRST_TEST);
}

private static void loadProperties(String argument, Properties properties)
        throws IOException {
    String fileName = argument.substring(Constants.PROPSFILE.length());
    try (FileInputStream input = new FileInputStream(fileName)) {
        properties.load(input);
    }
}

private static boolean booleanValue(String argument, String prefix) {
    return Project.toBoolean(argument.substring(prefix.length()));
}

private static int runSingleTest(String testClassName, RunnerOptions options) {
    JUnitTest test = new JUnitTest(testClassName);
    test.setProperties(options.properties);
    return launchTest(test, options.methodNames, options);
}

private static int runMultipleTests(
        String testsFile, RunnerOptions options) {
    int returnCode = SUCCESS;

    try (java.io.BufferedReader reader = new java.io.BufferedReader(
            new java.io.FileReader(testsFile))) {
        String line;
        while ((line = reader.readLine()) != null) {
            TestSpecification specification = parseTestSpecification(line);
            JUnitTest test = createTest(specification, options.properties);
            int code = launchTest(test, specification.methodNames, options);

            if (code != SUCCESS) {
                returnCode = handleFailedTest(
                    test, code, returnCode, options);
            }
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
        String methodList = testListSpecification
            .substring(colonIndex + 1)
            .replace('+', ',');
        methodNames = JUnitTest.parseTestMethodNamesList(methodList);
    }

    return new TestSpecification(
        testClassName,
        methodNames,
        tokens.nextToken(),
        tokens.nextToken());
}

private static JUnitTest createTest(
        TestSpecification specification, Properties properties) {
    JUnitTest test = new JUnitTest(specification.testClassName);
    test.setTodir(new File(specification.outputDirectory));
    test.setOutfile(specification.outputFile);
    test.setProperties(properties);
    return test;
}

private static int launchTest(
        JUnitTest test, String[] methodNames, RunnerOptions options) {
    return launch(
        test,
        methodNames,
        options.haltOnError,
        options.filterStackTrace,
        options.haltOnFailure,
        options.showOutput,
        options.outputToFormatters,
        options.logTestListenerEvents);
}

private static int handleFailedTest(
        JUnitTest test,
        int code,
        int currentReturnCode,
        RunnerOptions options) {
    boolean errorOccurred = code == ERRORS;
    boolean shouldHalt =
        (errorOccurred && options.haltOnError)
            || (code != SUCCESS && options.haltOnFailure);

    if (shouldHalt) {
        registerNonCrash();
        System.exit(code);
        return code;
    }

    if (options.logFailedTests) {
        System.out.println("TEST " + test.getName() + " FAILED");
    }

    return Math.max(currentReturnCode, code);
}

private static final class RunnerOptions {
    private String[] methodNames;
    private boolean multipleTests;
    private boolean haltOnError;
    private boolean haltOnFailure;
    private boolean filterStackTrace = true;
    private boolean showOutput;
    private boolean outputToFormatters = true;
    private boolean logFailedTests = true;
    private boolean logTestListenerEvents;
    private final Properties properties = new Properties();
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