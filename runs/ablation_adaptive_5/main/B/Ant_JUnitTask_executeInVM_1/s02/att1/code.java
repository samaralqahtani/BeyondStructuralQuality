private TestResultHolder executeInVM(JUnitTest arg) throws BuildException {
    ensureJUnitDelegate();

    JUnitTest test = prepareTest(arg);
    warnAboutIgnoredInVMOptions();

    CommandlineJava.SysProperties sysProperties =
        getCommandline().getSystemProperties();
    setSystemProperties(sysProperties);

    try {
        log("Using System properties " + System.getProperties(),
            Project.MSG_VERBOSE);

        configureInVMClassLoader();
        runner = createInVMRunner(test);
        addSummaryFormatter();
        runner.setPermissions(perm);
        addFormatters(test);

        runner.run();
        return createTestResult(runner.getRetCode());
    } finally {
        restoreInVMState(sysProperties);
    }
}

private void ensureJUnitDelegate() {
    if (delegate == null) {
        setupJUnitDelegate();
    }
}

private JUnitTest prepareTest(JUnitTest arg) {
    JUnitTest test = (JUnitTest) arg.clone();
    test.setProperties(getProject().getProperties());
    return test;
}

private void warnAboutIgnoredInVMOptions() {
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

private void configureInVMClassLoader() {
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

private JUnitTaskMirror.JUnitTestRunnerMirror createInVMRunner(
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

private void addFormatters(JUnitTest test) {
    FormatterElement[] formatterElements = mergeFormatters(test);
    for (int i = 0; i < formatterElements.length; i++) {
        addFormatter(formatterElements[i], test);
    }
}

private void addFormatter(FormatterElement formatter, JUnitTest test) {
    if (!formatter.shouldUse(this)) {
        return;
    }

    File outputFile = getOutput(formatter, test);
    if (outputFile == null) {
        formatter.setOutput(getDefaultOutput());
    } else {
        formatter.setOutfile(outputFile);
    }

    runner.addFormatter(formatter.createFormatter(classLoader));
}

private TestResultHolder createTestResult(int exitCode) {
    TestResultHolder result = new TestResultHolder();
    result.exitCode = exitCode;
    return result;
}

private void restoreInVMState(
        CommandlineJava.SysProperties sysProperties) {
    if (sysProperties != null) {
        sysProperties.restoreSystem();
    }

    if (classLoader != null) {
        classLoader.resetThreadContextLoader();
    }
}