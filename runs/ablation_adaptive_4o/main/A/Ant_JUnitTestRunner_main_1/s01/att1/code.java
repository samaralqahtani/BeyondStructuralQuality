public static void main(String[] args) throws IOException {
    if (args.length == 0) {
        System.err.println("required argument TestClassName missing");
        System.exit(ERRORS);
    }

    Config config = parseArguments(args);
    Properties props = loadProperties(config.propsFile);

    if (config.multipleTests) {
        executeMultipleTests(config, props);
    } else {
        executeSingleTest(config, props);
    }

    registerNonCrash();
    System.exit(config.returnCode);
}

private static Config parseArguments(String[] args) {
    Config config = new Config();
    config.testClassName = args[0];

    if (config.testClassName.startsWith(Constants.TESTSFILE)) {
        config.multipleTests = true;
        config.testClassName = config.testClassName.substring(Constants.TESTSFILE.length());
    }

    for (int i = 1; i < args.length; i++) {
        String arg = args[i];
        if (arg.startsWith(Constants.METHOD_NAMES)) {
            config.methods = parseMethods(arg, Constants.METHOD_NAMES);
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

private static String[] parseMethods(String arg, String prefix) {
    try {
        String methodsList = arg.substring(prefix.length());
        return JUnitTest.parseTestMethodNamesList(methodsList);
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

private static Properties loadProperties(String propsFile) throws IOException {
    Properties props = new Properties();
    if (propsFile != null) {
        try (FileInputStream in = new FileInputStream(propsFile)) {
            props.load(in);
        }
    }
    System.getProperties().forEach((key, value) -> props.put(key, value));
    return props;
}

private static void executeMultipleTests(Config config, Properties props) {
    try (BufferedReader reader = new BufferedReader(new FileReader(config.testClassName))) {
        String line;
        while ((line = reader.readLine()) != null) {
            TestSpec testSpec = parseTestSpec(line);
            JUnitTest test = createJUnitTest(testSpec, props);
            int code = launchTest(test, testSpec.methods, config);

            if (handleTestResult(code, config, test)) {
                return;
            }
        }
    } catch (IOException e) {
        e.printStackTrace();
    }
}

private static TestSpec parseTestSpec(String line) {
    StringTokenizer st = new StringTokenizer(line, ",");
    String testListSpec = st.nextToken();
    int colonIndex = testListSpec.indexOf(':');
    String testCaseName = (colonIndex == -1) ? testListSpec : testListSpec.substring(0, colonIndex);
    String[] methods = (colonIndex == -1) ? null : JUnitTest.parseTestMethodNamesList(
            testListSpec.substring(colonIndex + 1).replace('+', ','));
    return new TestSpec(testCaseName, methods, new File(st.nextToken()), st.nextToken());
}

private static JUnitTest createJUnitTest(TestSpec testSpec, Properties props) {
    JUnitTest test = new JUnitTest(testSpec.testCaseName);
    test.setTodir(testSpec.outputDir);
    test.setOutfile(testSpec.outputFile);
    test.setProperties(props);
    return test;
}

private static int launchTest(JUnitTest test, String[] methods, Config config) {
    return launch(test, methods, config.haltError, config.stackFilter, config.haltFail,
            config.showOut, config.outputToFormat, config.logTestListenerEvents);
}

private static boolean handleTestResult(int code, Config config, JUnitTest test) {
    boolean errorOccurred = (code == ERRORS);
    boolean failureOccurred = (code != SUCCESS);

    if (errorOccurred || failureOccurred) {
        if ((errorOccurred && config.haltError) || (failureOccurred && config.haltFail)) {
            registerNonCrash();
            System.exit(code);
        } else {
            config.returnCode = Math.max(config.returnCode, code);
            if (config.logFailedTests) {
                System.out.println("TEST " + test.getName() + " FAILED");
            }
        }
    }
    return false;
}

private static void executeSingleTest(Config config, Properties props) {
    JUnitTest test = new JUnitTest(config.testClassName);
    test.setProperties(props);
    config.returnCode = launchTest(test, config.methods, config);
}

// Helper classes for better encapsulation
private static class Config {
    String testClassName;
    boolean multipleTests = false;
    String[] methods = null;
    boolean haltError = false;
    boolean haltFail = false;
    boolean stackFilter = true;
    boolean showOut = false;
    boolean outputToFormat = true;
    boolean logFailedTests = true;
    boolean logTestListenerEvents = false;
    String crashFile = null;
    String propsFile = null;
    int returnCode = SUCCESS;
}

private static class TestSpec {
    String testCaseName;
    String[] methods;
    File outputDir;
    String outputFile;

    TestSpec(String testCaseName, String[] methods, File outputDir, String outputFile) {
        this.testCaseName = testCaseName;
        this.methods = methods;
        this.outputDir = outputDir;
        this.outputFile = outputFile;
    }
}