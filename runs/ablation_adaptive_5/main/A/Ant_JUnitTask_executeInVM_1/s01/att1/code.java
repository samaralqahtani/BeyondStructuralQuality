private TestResultHolder executeInVM(JUnitTest arg) throws BuildException {
    ensureDelegateInitialized();

    JUnitTest test = prepareTest(arg);
    logIgnoredInVmConfiguration();

    CommandlineJava.SysProperties sysProperties =
            getCommandline().getSystemProperties();
    applySystemProperties(sysProperties);

    try {
        log("Using System properties " + System.getProperties(),
                Project.MSG_VERBOSE);

        configureClassLoader();
        createRunner(test);
        addSummaryFormatter();
        addConfiguredFormatters(test);

        runner.run();
        return createResultHolder();
    } finally {
        restoreSystemProperties(sysProperties);
        resetContextClassLoader();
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

private void logIgnoredInVmConfiguration() {
    if (dir != null) {
        log("dir attribute ignored if running in the same VM",
                Project.MSG_WARN);
    }

    if (newEnvironment || env.getVariables() != null) {
        log("Changes to environment variables are ignored if running in "
                        + "the same VM.",
                Project.MSG_WARN);
    }

    if (getCommandline().getBootclasspath() != null) {
        log("bootclasspath is ignored if running in the same VM.",
                Project.MSG_WARN);
    }
}

private void applySystemProperties(
        CommandlineJava.SysProperties sysProperties) {
    if (sysProperties != null) {
        sysProperties.setSystem();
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

private void createRunner(JUnitTest test) {
    runner = delegate.newJUnitTestRunner(
            test,
            test.getMethods(),
            test.getHaltonerror(),
            test.getFiltertrace(),
            test.getHaltonfailure(),
            false,
            getEnableTestListenerEvents(),
            classLoader);
    runner.setPermissions(perm);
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
    for (int i = 0; i < formatters.length; i++) {
        addFormatterIfEnabled(formatters[i], test);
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

private TestResultHolder createResultHolder() {
    TestResultHolder result = new TestResultHolder();
    result.exitCode = runner.getRetCode();
    return result;
}

private void restoreSystemProperties(
        CommandlineJava.SysProperties sysProperties) {
    if (sysProperties != null) {
        sysProperties.restoreSystem();
    }
}

private void resetContextClassLoader() {
    if (classLoader != null) {
        classLoader.resetThreadContextLoader();
    }
}