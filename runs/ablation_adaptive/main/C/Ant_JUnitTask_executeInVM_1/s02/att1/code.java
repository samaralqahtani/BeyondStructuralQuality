private TestResultHolder executeInVM(JUnitTest arg) throws BuildException {
    setupJUnitDelegateIfNeeded();

    JUnitTest test = prepareTest(arg);
    logIgnoredAttributes();

    CommandlineJava.SysProperties sysProperties = getCommandline().getSystemProperties();
    if (sysProperties != null) {
        sysProperties.setSystem();
    }

    try {
        log("Using System properties " + System.getProperties(), Project.MSG_VERBOSE);
        setupClassLoader();

        runner = delegate.newJUnitTestRunner(test, test.getMethods(), test.getHaltonerror(),
                test.getFiltertrace(),
                test.getHaltonfailure(), false,
                getEnableTestListenerEvents(),
                classLoader);

        addSummaryFormatterIfNeeded();
        runner.setPermissions(perm);
        addFormatters(test);

        runner.run();
        TestResultHolder result = new TestResultHolder();
        result.exitCode = runner.getRetCode();
        return result;
    } finally {
        if (sysProperties != null) {
            sysProperties.restoreSystem();
        }
        if (classLoader != null) {
            classLoader.resetThreadContextLoader();
        }
    }
}

private void setupJUnitDelegateIfNeeded() {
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

private void addSummaryFormatterIfNeeded() {
    if (summary) {
        JUnitTaskMirror.SummaryJUnitResultFormatterMirror f = delegate.newSummaryJUnitResultFormatter();
        f.setWithOutAndErr(equalsWithOutAndErr(summaryValue));
        f.setOutput(getDefaultOutput());
        runner.addFormatter(f);
    }
}

private void addFormatters(JUnitTest test) {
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