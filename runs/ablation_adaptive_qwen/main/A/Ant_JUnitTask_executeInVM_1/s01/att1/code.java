private TestResultHolder executeInVM(JUnitTest arg) throws BuildException {
    prepareExecutionEnvironment();
    
    JUnitTest test = prepareTest(arg);
    
    CommandlineJava.SysProperties sysProperties = getCommandline().getSystemProperties();
    setupSystemProperties(sysProperties);
    
    try {
        return executeTest(test, sysProperties);
    } finally {
        cleanupExecutionEnvironment(sysProperties);
    }
}

private void prepareExecutionEnvironment() {
    if (delegate == null) {
        setupJUnitDelegate();
    }
    
    if (dir != null) {
        log("dir attribute ignored if running in the same VM", Project.MSG_WARN);
    }

    if (newEnvironment || null != env.getVariables()) {
        log("Changes to environment variables are ignored if running in the same VM.", 
            Project.MSG_WARN);
    }

    if (getCommandline().getBootclasspath() != null) {
        log("bootclasspath is ignored if running in the same VM.", Project.MSG_WARN);
    }
}

private JUnitTest prepareTest(JUnitTest arg) {
    JUnitTest test = (JUnitTest) arg.clone();
    test.setProperties(getProject().getProperties());
    return test;
}

private void setupSystemProperties(CommandlineJava.SysProperties sysProperties) {
    if (sysProperties != null) {
        sysProperties.setSystem();
    }
    
    log("Using System properties " + System.getProperties(), Project.MSG_VERBOSE);
    
    if (splitJunit) {
        classLoader = (AntClassLoader) delegate.getClass().getClassLoader();
    } else {
        createClassLoader();
    }
    
    if (classLoader != null) {
        classLoader.setThreadContextLoader();
    }
}

private TestResultHolder executeTest(JUnitTest test, CommandlineJava.SysProperties sysProperties) {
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
}

private void addSummaryFormatterIfNeeded() {
    if (summary) {
        JUnitTaskMirror.SummaryJUnitResultFormatterMirror f =
            delegate.newSummaryJUnitResultFormatter();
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

private void cleanupExecutionEnvironment(CommandlineJava.SysProperties sysProperties) {
    if (sysProperties != null) {
        sysProperties.restoreSystem();
    }
    if (classLoader != null) {
        classLoader.resetThreadContextLoader();
    }
}