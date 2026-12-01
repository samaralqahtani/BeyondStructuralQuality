private TestResultHolder executeInVM(JUnitTest arg) throws BuildException {
    setupJUnitDelegateIfNeeded();
    JUnitTest test = cloneAndSetProperties(arg);
    logIgnoredAttributes();
    setSystemProperties();

    try {
        logSystemProperties();
        setupClassLoader();
        setupTestRunner(test);
        addSummaryFormatterIfRequired();
        runner.setPermissions(perm);
        addFormattersToRunner(test);
        runner.run();

        return createTestResult();
    } finally {
        restoreSystemProperties();
        resetClassLoaderContext();
    }
}

private void setupJUnitDelegateIfNeeded() {
    if (delegate == null) {
        setupJUnitDelegate();
    }
}

private JUnitTest cloneAndSetProperties(JUnitTest arg) {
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

private void setSystemProperties() {
    CommandlineJava.SysProperties sysProperties = getCommandline().getSystemProperties();
    if (sysProperties != null) {
        sysProperties.setSystem();
    }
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

private void setupTestRunner(JUnitTest test) {
    runner = delegate.newJUnitTestRunner(test, test.getMethods(), test.getHaltonerror(),
            test.getFiltertrace(),
            test.getHaltonfailure(), false,
            getEnableTestListenerEvents(),
            classLoader);
}

private void addSummaryFormatterIfRequired() {
    if (summary) {
        JUnitTaskMirror.SummaryJUnitResultFormatterMirror f = delegate.newSummaryJUnitResultFormatter();
        f.setWithOutAndErr(equalsWithOutAndErr(summaryValue));
        f.setOutput(getDefaultOutput());
        runner.addFormatter(f);
    }
}

private void addFormattersToRunner(JUnitTest test) {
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

private void restoreSystemProperties() {
    CommandlineJava.SysProperties sysProperties = getCommandline().getSystemProperties();
    if (sysProperties != null) {
        sysProperties.restoreSystem();
    }
}

private void resetClassLoaderContext() {
    if (classLoader != null) {
        classLoader.resetThreadContextLoader();
    }
}