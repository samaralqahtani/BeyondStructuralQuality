private TestResultHolder executeInVM(JUnitTest arg) throws BuildException {
    setupDelegateIfNull();
    JUnitTest test = cloneAndSetProperties(arg);
    logWarnings();
    setSystemProperties();
    setupRunner(test);
    addFormatters(test);
    return runTestAndRestoreSystem();
}

private void setupDelegateIfNull() {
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

private void setSystemProperties() {
    CommandlineJava.SysProperties sysProperties = getCommandline().getSystemProperties();
    if (sysProperties != null) {
        sysProperties.setSystem();
    }
}

private void setupRunner(JUnitTest test) {
    log("Using System properties " + System.getProperties(), Project.MSG_VERBOSE);
    if (splitJunit) {
        classLoader = (AntClassLoader) delegate.getClass().getClassLoader();
    } else {
        createClassLoader();
    }
    if (classLoader != null) {
        classLoader.setThreadContextLoader();
    }
    runner = delegate.newJUnitTestRunner(test, test.getMethods(), test.getHaltonerror(),
            test.getFiltertrace(),
            test.getHaltonfailure(), false,
            getEnableTestListenerEvents(),
            classLoader);
    if (summary) {
        JUnitTaskMirror.SummaryJUnitResultFormatterMirror f = delegate.newSummaryJUnitResultFormatter();
        f.setWithOutAndErr(equalsWithOutAndErr(summaryValue));
        f.setOutput(getDefaultOutput());
        runner.addFormatter(f);
    }
    runner.setPermissions(perm);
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

private TestResultHolder runTestAndRestoreSystem() {
    runner.run();
    TestResultHolder result = new TestResultHolder();
    result.exitCode = runner.getRetCode();
    restoreSystem();
    return result;
}

private void restoreSystem() {
    CommandlineJava.SysProperties sysProperties = getCommandline().getSystemProperties();
    if (sysProperties != null) {
        sysProperties.restoreSystem();
    }
    if (classLoader != null) {
        classLoader.resetThreadContextLoader();
    }
}