private TestResultHolder executeInVM(JUnitTest arg) throws BuildException {
    ensureDelegateInitialized();
    JUnitTest test = prepareTest(arg);
    validateVMExecutionEnvironment();

    CommandlineJava.SysProperties sysProperties = setupSystemProperties();

    try {
        setupClassLoader();
        initializeRunner(test);

        if (summary) {
            addSummaryFormatter();
        }

        addFormattersToRunner(test);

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

private void validateVMExecutionEnvironment() {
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

private CommandlineJava.SysProperties setupSystemProperties() {
    CommandlineJava.SysProperties sysProperties = getCommandline().getSystemProperties();
    if (sysProperties != null) {
        sysProperties.setSystem();
    }
    log("Using System properties " + System.getProperties(), Project.MSG_VERBOSE);
    return sysProperties;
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

private void initializeRunner(JUnitTest test) {
    runner = delegate.newJUnitTestRunner(
        test, test.getMethods(), test.getHaltonerror(),
        test.getFiltertrace(), test.getHaltonfailure(),
        false, getEnableTestListenerEvents(), classLoader
    );
    runner.setPermissions(perm);
}

private void addSummaryFormatter() {
    JUnitTaskMirror.SummaryJUnitResultFormatterMirror summaryFormatter = delegate.newSummaryJUnitResultFormatter();
    summaryFormatter.setWithOutAndErr(equalsWithOutAndErr(summaryValue));
    summaryFormatter.setOutput(getDefaultOutput());
    runner.addFormatter(summaryFormatter);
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