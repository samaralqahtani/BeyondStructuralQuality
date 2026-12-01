private TestResultHolder executeInVM(JUnitTest arg) throws BuildException {
    setupDelegateIfNeeded();

    JUnitTest test = prepareTest(arg);
    logIgnoredAttributes();

    CommandlineJava.SysProperties sysProperties = setSystemProperties();

    try {
        logSystemProperties();
        setupClassLoader(test);

        setupRunner(test);
        setupSummaryFormatter();

        runner.setPermissions(perm);

        setupFormatters(test);

        runner.run();

        return createTestResult();
    } finally {
        restoreSystemProperties(sysProperties);
        resetClassLoader();
    }
}

private void setupDelegateIfNeeded() {
    if (delegate == null) {
        setupJUnitDelegate();
    }
}

private JUnitTest prepareTest(JUnitTest arg) {
    JUnitTest test = (JUnitTest) arg.clone();
    test.setProperties(getProject().getProperties());
    return test;
}

private void logIgnoredAttributes() {
    if (dir != null) {
        log("dir attribute ignored if running in the same VM", Project.MSG_WARN);
    }

    if (newEnvironment || null != env.getVariables()) {
        log("Changes to environment variables are ignored if running in the same VM.", Project.MSG_WARN);
    }

    if (getCommandline().getBootclasspath() != null) {
        log("bootclasspath is ignored if running in the same VM.", Project.MSG_WARN);
    }
}

private CommandlineJava.SysProperties setSystemProperties() {
    CommandlineJava.SysProperties sysProperties = getCommandline().getSystemProperties();
    if (sysProperties != null) {
        sysProperties.setSystem();
    }
    return sysProperties;
}

private void logSystemProperties() {
    log("Using System properties " + System.getProperties(), Project.MSG_VERBOSE);
}

private void setupClassLoader(JUnitTest test) {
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
    runner = delegate.newJUnitTestRunner(test, test.getMethods(), test.getHaltonerror(),
            test.getFiltertrace(),
            test.getHaltonfailure(), false,
            getEnableTestListenerEvents(),
            classLoader);
}

private void setupSummaryFormatter() {
    if (summary) {
        JUnitTaskMirror.SummaryJUnitResultFormatterMirror f = delegate.newSummaryJUnitResultFormatter();
        f.setWithOutAndErr(equalsWithOutAndErr(summaryValue));
        f.setOutput(getDefaultOutput());
        runner.addFormatter(f);
    }
}

private void setupFormatters(JUnitTest test) {
    final FormatterElement[] feArray = mergeFormatters(test);
    for (int i = 0; i < feArray.length; i++) {
        FormatterElement fe = feArray[i];
        if (fe.shouldUse(this)) {
            File outFile = getOutput(fe, test);
            if (outFile != null) {
                fe.setOutfile(outFile);
            } else {
                fe.setOutput(getDefaultOutput());
            }
            runner.addFormatter(fe.createFormatter(classLoader));
        }
    }
}

private TestResultHolder createTestResult() {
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