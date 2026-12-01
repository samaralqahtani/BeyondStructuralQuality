private TestResultHolder executeInVM(JUnitTest arg) throws BuildException {
    ensureDelegateInitialized();
    JUnitTest test = prepareTest(arg);

    validateEnvironment();

    CommandlineJava.SysProperties sysProperties = configureSystemProperties();

    try {
        logSystemProperties();
        setupClassLoader();

        runner = createTestRunner(test);

        configureSummaryFormatter();

        configureFormatters(test);

        runner.run();

        return collectTestResults();
    } finally {
        restoreSystemProperties(sysProperties);
        resetClassLoader();
    }
}

private void ensureDelegateInitialized() {
    if (delegate == null) {
        setupJUnitDelegate();
    }
}

private JUnitTest prepareTest(JUnitTest arg) {
    JUnitTest test = (JUnitTest) arg.clone();
    test.setProperties(getProject().getProperties());
    return test;
}

private void validateEnvironment() {
    if (dir != null) {
        log("dir attribute ignored if running in the same VM", Project.MSG_WARN);
    }

    if (newEnvironment || envHasVariables()) {
        log("Changes to environment variables are ignored if running in the same VM.", Project.MSG_WARN);
    }

    if (getCommandline().getBootclasspath() != null) {
        log("bootclasspath is ignored if running in the same VM.", Project.MSG_WARN);
    }
}

private boolean envHasVariables() {
    return env != null && env.getVariables() != null;
}

private CommandlineJava.SysProperties configureSystemProperties() {
    CommandlineJava.SysProperties sysProperties = getCommandline().getSystemProperties();
    if (sysProperties != null) {
        sysProperties.setSystem();
    }
    return sysProperties;
}

private void logSystemProperties() {
    log("Using System properties " + System.getProperties(), Project.MSG_VERBOSE);
}

private void setupClassLoader() {
    if (splitJunit) {
        classLoader = (AntClassLoader) delegate.getClass().getClassLoader();
    } else {
        createClassLoader();
    }
    if (classLoader != null) {
        classLoader.setThreadContextLoader();
    }
}

private JUnitTaskMirror.JUnitTestRunnerMirror createTestRunner(JUnitTest test) {
    return delegate.newJUnitTestRunner(
        test,
        test.getMethods(),
        test.getHaltonerror(),
        test.getFiltertrace(),
        test.getHaltonfailure(),
        false,
        getEnableTestListenerEvents(),
        classLoader
    );
}

private void configureSummaryFormatter() {
    if (summary) {
        JUnitTaskMirror.SummaryJUnitResultFormatterMirror formatter = delegate.newSummaryJUnitResultFormatter();
        formatter.setWithOutAndErr(equalsWithOutAndErr(summaryValue));
        formatter.setOutput(getDefaultOutput());
        runner.addFormatter(formatter);
    }
}

private void configureFormatters(JUnitTest test) {
    FormatterElement[] formatters = mergeFormatters(test);
    for (int i = 0; i < formatters.length; i++) { // Use traditional for-loop for Java 1.4 compatibility
        FormatterElement formatter = formatters[i];
        if (formatter.shouldUse(this)) {
            configureFormatterOutput(formatter, test);
            runner.addFormatter(formatter.createFormatter(classLoader));
        }
    }
}

private void configureFormatterOutput(FormatterElement formatter, JUnitTest test) {
    File outFile = getOutput(formatter, test);
    if (outFile != null) {
        formatter.setOutfile(outFile);
    } else {
        formatter.setOutput(getDefaultOutput());
    }
}

private TestResultHolder collectTestResults() {
    TestResultHolder result = new TestResultHolder();
    result.exitCode = runner.getRetCode();
    return result;
}

private void restoreSystemProperties(CommandlineJava.SysProperties sysProperties) {
    if (sysProperties != null) {
        sysProperties.restoreSystem();
    }
}

private void resetClassLoader() {
    if (classLoader != null) {
        classLoader.resetThreadContextLoader();
    }
}