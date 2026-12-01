private TestResultHolder executeInVM(JUnitTest arg) throws BuildException {
    setupDelegateIfNeeded();
    JUnitTest test = cloneAndSetProperties(arg);
    logWarnings();

    CommandlineJava.SysProperties sysProperties = setSystemProperties();

    try {
        logSystemProperties();
        setupClassLoader();
        setupRunner(test);
        addFormatters(test);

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

private JUnitTest cloneAndSetProperties(JUnitTest arg) {
    JUnitTest test = (JUnitTest) arg.clone();
    test.setProperties(getProject().getProperties());
    return test;
}

private void logWarnings() {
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

private void setupRunner(JUnitTest test) {
    runner = delegate.newJUnitTestRunner(test, test.getMethods(), test.getHaltonerror(),
            test.getFiltertrace(),
            test.getHaltonfailure(), false,
            getEnableTestListenerEvents(),
            classLoader);
    runner.setPermissions(perm);
    if (summary) {
        addSummaryFormatter();
    }
}

private void addSummaryFormatter() {
    JUnitTaskMirror.SummaryJUnitResultFormatterMirror f = delegate.newSummaryJUnitResultFormatter();
    f.setWithOutAndErr(equalsWithOutAndErr(summaryValue));
    f.setOutput(getDefaultOutput());
    runner.addFormatter(f);
}

private void addFormatters(JUnitTest test) {
    final FormatterElement[] feArray = mergeFormatters(test);
    for (FormatterElement fe : feArray) {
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