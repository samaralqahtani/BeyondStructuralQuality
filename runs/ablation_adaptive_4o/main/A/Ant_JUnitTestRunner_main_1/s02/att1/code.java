public static void main(String[] args) throws IOException {
    if (args.length == 0) {
        System.err.println("required argument TestClassName missing");
        System.exit(ERRORS);
    }

    TestConfig config = parseArguments(args);
    Properties props = loadProperties(config.propsFile);

    if (config.multipleTests) {
        handleMultipleTests(config, props);
    } else {
        handleSingleTest(config, props);
    }

    registerNonCrash();
    System.exit(config.returnCode);
}

private static TestConfig parseArguments(String[] args) {
    TestConfig config = new TestConfig();
    config.testClassName = args[0];

    if (config.testClassName.startsWith(Constants.TESTSFILE)) {
        config.multipleTests = true;
        config.testClassName = config.testClassName.substring(Constants.TESTSFILE.length());
    }

    for (int i = 1; i < args.length; i++) {
        String arg = args[i];
        if (arg.startsWith(Constants.METHOD_NAMES)) {
            config.methods = parseMethodNames(arg, Constants.METHOD_NAMES);
        } else if (arg.startsWith(Constants.HALT_ON_ERROR)) {
            config.haltError = parseBoolean(arg, Constants.HALT_ON_ERROR);
        } else if (arg.startsWith(Constants.HALT_ON_FAILURE)) {
            config.haltFail = parseBoolean(arg, Constants.HALT_ON_FAILURE);
        } else if (arg.startsWith(Constants.FILTERTRACE)) {
            config.stackFilter = parseBoolean(arg, Constants.FILTERTRACE);
        } else if (arg.startsWith(Constants.CRASHFILE)) {
            config.crashFile = arg.substring(Constants.CRASHFILE.length());
            registerTestCase(Constants.BEFORE_FIRST_TEST);
        } else if (arg.startsWith(Constants.FORMATTER)) {
            createFormatter(arg, Constants.FORMATTER);
        } else if (arg.startsWith(Constants.PROPSFILE)) {
            config.propsFile = arg.substring(Constants.PROPSFILE.length());
        } else if (arg.startsWith(Constants.SHOWOUTPUT)) {
            config.showOut = parseBoolean(arg, Constants.SHOWOUTPUT);
        } else if (arg.startsWith(Constants.LOGTESTLISTENEREVENTS)) {
            config.logTestListenerEvents = parseBoolean(arg, Constants.LOGTESTLISTENEREVENTS);
        } else if (arg.startsWith(Constants.OUTPUT_TO_FORMATTERS)) {
            config.outputToFormat = parseBoolean(arg, Constants.OUTPUT_TO_FORMATTERS);
        } else if (arg.startsWith(Constants.LOG_FAILED_TESTS)) {
            config.logFailedTests = parseBoolean(arg, Constants.LOG_FAILED_TESTS);
        }
    }

    return config;
}

private static Properties loadProperties(String propsFile) throws IOException {
    Properties props = new Properties();
    if (propsFile != null) {
        try (FileInputStream in = new FileInputStream(propsFile)) {
            props.load(in);
        }
    }
    props.putAll(System.getProperties());
    return props;
}

private static void handleMultipleTests(TestConfig config, Properties props) {
    try (BufferedReader reader = new BufferedReader(new FileReader(config.testClassName))) {
        String line;
        while ((line = reader.readLine()) != null) {
            TestCaseConfig testCaseConfig = parseTestCaseLine(line, props);
            int code = launchTest(testCaseConfig, config);
            handleTestResult(code, testCaseConfig, config);
        }
    } catch (IOException e) {
        e.printStackTrace();
    }
}

private static void handleSingleTest(TestConfig config, Properties props) {
    JUnitTest test = new JUnitTest(config.testClassName);
    test.setProperties(props);
    config.returnCode = launch(test, config.methods, config.haltError, config.stackFilter,
            config.haltFail, config.showOut, config.outputToFormat, config.logTestListenerEvents);
}

private static TestCaseConfig parseTestCaseLine(String line, Properties props) {
    StringTokenizer tokenizer = new StringTokenizer(line, ",");
    String testListSpec = tokenizer.nextToken();
    String testCaseName = testListSpec.contains(":") ?
            testListSpec.substring(0, testListSpec.indexOf(':')) : testListSpec;
    String[] testMethodNames = testListSpec.contains(":") ?
            JUnitTest.parseTestMethodNamesList(testListSpec.substring(testListSpec.indexOf(':') + 1).replace('+', ',')) : null;

    JUnitTest test = new JUnitTest(testCaseName);
    test.setTodir(new File(tokenizer.nextToken()));
    test.setOutfile(tokenizer.nextToken());
    test.setProperties(props);

    return new TestCaseConfig(test, testMethodNames);
}

private static int launchTest(TestCaseConfig testCaseConfig, TestConfig config) {
    return launch(testCaseConfig.test, testCaseConfig.methods, config.haltError, config.stackFilter,
            config.haltFail, config.showOut, config.outputToFormat, config.logTestListenerEvents);
}

private static void handleTestResult(int code, TestCaseConfig testCaseConfig, TestConfig config) {
    boolean errorOccurred = (code == ERRORS);
    boolean failureOccurred = (code != SUCCESS);

    if ((errorOccurred && config.haltError) || (failureOccurred && config.haltFail)) {
        registerNonCrash();
        System.exit(code);
    } else {
        if (code > config.returnCode) {
            config.returnCode = code;
        }
        if (config.logFailedTests) {
            System.out.println("TEST " + testCaseConfig.test.getName() + " FAILED");
        }
    }
}

private static String[] parseMethodNames(String arg, String prefix) {
    try {
        return JUnitTest.parseTestMethodNamesList(arg.substring(prefix.length()));
    } catch (IllegalArgumentException ex) {
        System.err.println("Invalid specification of test method names: " + arg);
        System.exit(ERRORS);
        return null; // Unreachable, but required for compilation
    }
}

private static boolean parseBoolean(String arg, String prefix) {
    return Project.toBoolean(arg.substring(prefix.length()));
}

private static void createFormatter(String arg, String prefix) {
    try {
        createAndStoreFormatter(arg.substring(prefix.length()));
    } catch (BuildException be) {
        System.err.println(be.getMessage());
        System.exit(ERRORS);
    }
}

private static class TestConfig {
    String testClassName;
    boolean multipleTests = false;
    String[] methods = null;
    boolean haltError = false;
    boolean haltFail = false;
    boolean stackFilter = true;
    String crashFile = null;
    String propsFile = null;
    boolean showOut = false;
    boolean outputToFormat = true;
    boolean logFailedTests = true;
    boolean logTestListenerEvents = false;
    int returnCode = SUCCESS;
}

private static class TestCaseConfig {
    JUnitTest test;
    String[] methods;

    TestCaseConfig(JUnitTest test, String[] methods) {
        this.test = test;
        this.methods = methods;
    }
}