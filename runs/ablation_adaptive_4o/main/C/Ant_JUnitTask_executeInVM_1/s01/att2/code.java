private TestResultHolder executeInVM(JUnitTest arg) throws BuildException {
    ensureDelegateInitialized();
    JUnitTest test = prepareTest(arg);

    validateIgnoredAttributes();

    CommandlineJava.SysProperties sysProperties = applySystemProperties();

    try {
        logSystemProperties();
        setupClassLoader();

        runner = createTestRunner(test);

        if (summary) {
            configureSummaryFormatter();
        }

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

private void validateIgnoredAttributes() {
    if (dir != null) {
        log("dir attribute ignored if running in the same VM", Project.MSG_WARN);
    }

    if (newEnvironment || env.getVariables() != null) {
        log("Changes to environment variables are ignored if running in the same VM.", Project.MSG_WARN);
    }

    if (getCommandline().getBootclasspath() != null) {
        log("bootclasspath is ignored if running in the same VM.", Project.MSG_WARN);
    }
}

private CommandlineJava.SysProperties applySystemProperties() {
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
    JUnitTaskMirror.SummaryJUnitResultFormatterMirror formatter = delegate.newSummaryJUnitResultFormatter();
    formatter.setWithOutAndErr(equalsWithOutAndErr(summaryValue));
    formatter.setOutput(getDefaultOutput());
    runner.addFormatter(formatter);
}

private void configureFormatters(JUnitTest test) {
    FormatterElement[] formatters = mergeFormatters(test);
    for (int i = 0; i < formatters.length; i++) { // Replaced enhanced for-loop for Java 1.4 compatibility
        FormatterElement formatter = formatters[i];
        if (formatter.shouldUse(this)) {
            File outFile = getOutput(formatter, test);
            if (outFile != null) {
                formatter.setOutfile(outFile);
            } else {
                formatter.setOutput(getDefaultOutput());
            }
            runner.addFormatter(formatter.createFormatter(classLoader));
        }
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