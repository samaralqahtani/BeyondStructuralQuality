private TestResultHolder executeInVM(JUnitTest arg) throws BuildException {
    ensureDelegateInitialized();
    JUnitTest test = prepareTest(arg);
    validateIgnoredAttributes();

    CommandlineJava.SysProperties sysProperties = applySystemProperties();

    try {
        logSystemProperties();
        initializeClassLoader();
        setupRunner(test);

        if (summary) {
            addSummaryFormatter();
        }

        configureRunnerPermissions();
        addFormattersToRunner(test);

        runner.run();
        return createTestResultHolder();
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

private void initializeClassLoader() {
    if (splitJunit) {
        classLoader = (AntClassLoader) delegate.getClass().getClassLoader();
    } else {
        createClassLoader();
    }
    if (classLoader != null) {
        classLoader.setThreadContextLoader();
    }
}

private void setupRunner(JUnitTest test) {
    runner = delegate.newJUnitTestRunner(
        test, test.getMethods(), test.getHaltonerror(),
        test.getFiltertrace(), test.getHaltonfailure(), false,
        getEnableTestListenerEvents(), classLoader
    );
}

private void addSummaryFormatter() {
    JUnitTaskMirror.SummaryJUnitResultFormatterMirror formatter = delegate.newSummaryJUnitResultFormatter();
    formatter.setWithOutAndErr(equalsWithOutAndErr(summaryValue));
    formatter.setOutput(getDefaultOutput());
    runner.addFormatter(formatter);
}

private void configureRunnerPermissions() {
    runner.setPermissions(perm);
}

private void addFormattersToRunner(JUnitTest test) {
    FormatterElement[] formatters = mergeFormatters(test);
    for (FormatterElement formatter : formatters) {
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

private TestResultHolder createTestResultHolder() {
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