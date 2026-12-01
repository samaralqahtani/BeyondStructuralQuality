private TestResultHolder executeInVM(JUnitTest arg) throws BuildException {
    ensureDelegateInitialized();

    JUnitTest test = prepareTest(arg);
    logIgnoredInVmOptions();

    CommandlineJava.SysProperties sysProperties =
        getCommandline().getSystemProperties();

    if (sysProperties != null) {
        sysProperties.setSystem();
    }

    try {
        return runTestInVm(test);
    } finally {
        restoreSystemState(sysProperties);
    }
}

private void ensureDelegateInitialized() {
    if (delegate == null) {
        setupJUnitDelegate();
    }
}

private JUnitTest prepareTest(JUnitTest source) {
    JUnitTest test = (JUnitTest) source.clone();
    test.setProperties(getProject().getProperties());
    return test;
}

private void logIgnoredInVmOptions() {
    if (dir != null) {
        log("dir attribute ignored if running in the same VM",
            Project.MSG_WARN);
    }

    if (newEnvironment || env.getVariables() != null) {
        log("Changes to environment variables are ignored if running in "
            + "the same VM.", Project.MSG_WARN);
    }

    if (getCommandline().getBootclasspath() != null) {
        log("bootclasspath is ignored if running in the same VM.",
            Project.MSG_WARN);
    }
}

private TestResultHolder runTestInVm(JUnitTest test) throws BuildException {
    log("Using System properties " + System.getProperties(),
        Project.MSG_VERBOSE);

    initializeClassLoader();
    setThreadContextClassLoader();

    runner = createTestRunner(test);
    addSummaryFormatter();
    runner.setPermissions(perm);
    addConfiguredFormatters(test);

    runner.run();

    TestResultHolder result = new TestResultHolder();
    result.exitCode = runner.getRetCode();
    return result;
}

private void initializeClassLoader() {
    if (splitJunit) {
        classLoader = (AntClassLoader) delegate.getClass().getClassLoader();
    } else {
        createClassLoader();
    }
}

private void setThreadContextClassLoader() {
    if (classLoader != null) {
        classLoader.setThreadContextLoader();
    }
}

private JUnitTaskMirror.JUnitTestRunnerMirror createTestRunner(
        JUnitTest test) {
    return delegate.newJUnitTestRunner(
        test,
        test.getMethods(),
        test.getHaltonerror(),
        test.getFiltertrace(),
        test.getHaltonfailure(),
        false,
        getEnableTestListenerEvents(),
        classLoader);
}

private void addSummaryFormatter() {
    if (!summary) {
        return;
    }

    JUnitTaskMirror.SummaryJUnitResultFormatterMirror formatter =
        delegate.newSummaryJUnitResultFormatter();
    formatter.setWithOutAndErr(equalsWithOutAndErr(summaryValue));
    formatter.setOutput(getDefaultOutput());
    runner.addFormatter(formatter);
}

private void addConfiguredFormatters(JUnitTest test) {
    FormatterElement[] formatters = mergeFormatters(test);

    for (FormatterElement formatter : formatters) {
        if (formatter.shouldUse(this)) {
            configureFormatterOutput(formatter, test);
            runner.addFormatter(formatter.createFormatter(classLoader));
        }
    }
}

private void configureFormatterOutput(
        FormatterElement formatter, JUnitTest test) {
    File outputFile = getOutput(formatter, test);

    if (outputFile != null) {
        formatter.setOutfile(outputFile);
    } else {
        formatter.setOutput(getDefaultOutput());
    }
}

private void restoreSystemState(
        CommandlineJava.SysProperties sysProperties) {
    if (sysProperties != null) {
        sysProperties.restoreSystem();
    }

    if (classLoader != null) {
        classLoader.resetThreadContextLoader();
    }
}