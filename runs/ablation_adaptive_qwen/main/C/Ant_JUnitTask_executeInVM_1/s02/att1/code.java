private TestResultHolder executeInVM(JUnitTest arg) throws BuildException {
    if (delegate == null) {
        setupJUnitDelegate();
    }

    JUnitTest test = (JUnitTest) arg.clone();
    test.setProperties(getProject().getProperties());
    
    logWarningsForIgnoredAttributes();
    
    CommandlineJava.SysProperties sysProperties = getCommandline().getSystemProperties();
    if (sysProperties != null) {
        sysProperties.setSystem();
    }

    try {
        return executeTestWithRunner(test, sysProperties);
    } finally {
        cleanupSystemProperties(sysProperties);
    }
}

private void logWarningsForIgnoredAttributes() {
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

private TestResultHolder executeTestWithRunner(JUnitTest test, 
                                               CommandlineJava.SysProperties sysProperties) {
    log("Using System properties " + System.getProperties(), Project.MSG_VERBOSE);
    
    setupClassLoader();
    
    if (classLoader != null) {
        classLoader.setThreadContextLoader();
    }
    
    runner = delegate.newJUnitTestRunner(test, test.getMethods(), test.getHaltonerror(),
                                         test.getFiltertrace(), test.getHaltonfailure(), 
                                         false, getEnableTestListenerEvents(), classLoader);
    
    addSummaryFormatterIfRequired();
    runner.setPermissions(perm);
    addFormatters(test);
    
    runner.run();
    TestResultHolder result = new TestResultHolder();
    result.exitCode = runner.getRetCode();
    return result;
}

private void setupClassLoader() {
    if (splitJunit) {
        classLoader = (AntClassLoader) delegate.getClass().getClassLoader();
    } else {
        createClassLoader();
    }
}

private void addSummaryFormatterIfRequired() {
    if (summary) {
        JUnitTaskMirror.SummaryJUnitResultFormatterMirror f = 
            delegate.newSummaryJUnitResultFormatter();
        f.setWithOutAndErr(equalsWithOutAndErr(summaryValue));
        f.setOutput(getDefaultOutput());
        runner.addFormatter(f);
    }
}

private void addFormatters(JUnitTest test) throws BuildException {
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

private void cleanupSystemProperties(CommandlineJava.SysProperties sysProperties) {
    if (sysProperties != null) {
        sysProperties.restoreSystem();
    }
    if (classLoader != null) {
        classLoader.resetThreadContextLoader();
    }
}