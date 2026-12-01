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
        log("Using System properties " + System.getProperties(),
                Project.MSG_VERBOSE);

        configureClassLoader();
        configureRunner(test);

        runner.run();
        return createResult(runner.getRetCode());
    } finally {
        restoreExecutionEnvironment(sysProperties);
    }
}

private void ensureDelegateInitialized() {
    if (delegate == null) {
        setupJUnitDelegate();
    }
}

private JUnitTest prepareTest(JUnitTest original) {
    JUnitTest test = (JUnitTest) original.clone();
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

private void configureClassLoader() {
    if (splitJunit) {
        classLoader = (AntClassLoader) delegate.getClass().getClassLoader();
    } else {
        createClassLoader();
    }

    if (classLoader != null) {
        classLoader.setThreadContextLoader();
    }
}

private void configureRunner(JUnitTest test) {
    runner = delegate.newJUnitTestRunner(
            test,
            test.getMethods(),
            test.getHaltonerror(),
            test.getFiltertrace(),
            test.getHaltonfailure(),
            false,
            getEnableTestListenerEvents(),
            classLoader);

    addSummaryFormatter();
    runner.setPermissions(perm);
    addFormatters(test);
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

private TestResultHolder createResult(int exitCode) {
    TestResultHolder result = new TestResultHolder();
    result.exitCode = exitCode;
    return result;
}

private void restoreExecutionEnvironment(
        CommandlineJava.SysProperties sysProperties) {
    try {
        if (sysProperties != null) {
            sysProperties.restoreSystem();
        }
    } finally {
        if (classLoader != null) {
            classLoader.resetThreadContextLoader();
        }
    }
}