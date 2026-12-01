private TestResultHolder executeInVM(JUnitTest arg) throws BuildException {
    ensureDelegate();

    JUnitTest test = prepareTest(arg);
    logIgnoredInVmOptions();

    CommandlineJava.SysProperties sysProperties =
        getCommandline().getSystemProperties();
    setSystemProperties(sysProperties);

    try {
        log("Using System properties " + System.getProperties(),
            Project.MSG_VERBOSE);

        configureInVmClassLoader();
        runner = createInVmRunner(test);
        configureRunner(test);
        runner.run();

        return createTestResult(runner.getRetCode());
    } finally {
        restoreInVmState(sysProperties);
    }
}

private void ensureDelegate() {
    if (delegate == null) {
        setupJUnitDelegate();
    }
}

private JUnitTest prepareTest(JUnitTest arg) {
    JUnitTest test = (JUnitTest) arg.clone();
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

private void setSystemProperties(
        CommandlineJava.SysProperties sysProperties) {
    if (sysProperties != null) {
        sysProperties.setSystem();
    }
}

private void configureInVmClassLoader() {
    if (splitJunit) {
        classLoader =
            (AntClassLoader) delegate.getClass().getClassLoader();
    } else {
        createClassLoader();
    }

    if (classLoader != null) {
        classLoader.setThreadContextLoader();
    }
}

private JUnitTaskMirror.JUnitTestRunnerMirror createInVmRunner(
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

private void configureRunner(JUnitTest test) {
    addSummaryFormatter();
    runner.setPermissions(perm);
    addConfiguredFormatters(test);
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
    FormatterElement[] formatterElements = mergeFormatters(test);

    for (int i = 0; i < formatterElements.length; i++) {
        addFormatterIfEnabled(formatterElements[i], test);
    }
}

private void addFormatterIfEnabled(FormatterElement formatter,
                                   JUnitTest test) {
    if (!formatter.shouldUse(this)) {
        return;
    }

    File outputFile = getOutput(formatter, test);
    if (outputFile != null) {
        formatter.setOutfile(outputFile);
    } else {
        formatter.setOutput(getDefaultOutput());
    }

    runner.addFormatter(formatter.createFormatter(classLoader));
}

private TestResultHolder createTestResult(int exitCode) {
    TestResultHolder result = new TestResultHolder();
    result.exitCode = exitCode;
    return result;
}

private void restoreInVmState(
        CommandlineJava.SysProperties sysProperties) {
    if (sysProperties != null) {
        sysProperties.restoreSystem();
    }

    if (classLoader != null) {
        classLoader.resetThreadContextLoader();
    }
}