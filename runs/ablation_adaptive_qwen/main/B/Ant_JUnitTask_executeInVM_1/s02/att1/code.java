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
        return executeTestWithCleanup(test, sysProperties);
    } finally {
        restoreSystemProperties(sysProperties);
    }
}

private void logWarningsForIgnoredAttributes() {
    if (dir != null) {
        log("dir attribute ignored if running in the same VM", Project.MSG_WARN);
    }

    if (newEnvironment || null != env.getVariables()) {
        log("Changes to environment variables are ignored if running in "
            + "the same VM.", Project.MSG_WARN);
    }

    if (getCommandline().getBootclasspath() != null) {
        log("bootclasspath is ignored if running in the same VM.", Project.MSG_WARN);
    }
}

private TestResultHolder executeTestWithCleanup(JUnitTest test, 
                                               CommandlineJava.SysProperties sysProperties) {
    log("Using System properties " + System.getProperties(), Project.MSG_VERBOSE);
    
    setupClassLoader();
    setThreadContextLoader();
    
    try {
        runner = delegate.newJUnitTestRunner(test, test.getMethods(), test.getHaltonerror(),
                                             test.getFiltertrace(),
                                             test.getHaltonfailure(), false,
                                             getEnableTestListenerEvents(),
                                             classLoader);
        
        addSummaryFormatterIfEnabled(test);
        runner.setPermissions(perm);
        addConfiguredFormatters(test);

        runner.run();
        TestResultHolder result = new TestResultHolder();
        result.exitCode = runner.getRetCode();
        return result;
    } finally {
        resetThreadContextLoader();
    }
}

private void setupClassLoader() {
    if (splitJunit) {
        classLoader = (AntClassLoader) delegate.getClass().getClassLoader();
    } else {
        createClassLoader();
    }
}

private void setThreadContextLoader() {
    if (classLoader != null) {
        classLoader.setThreadContextLoader();
    }
}

private void resetThreadContextLoader() {
    if (classLoader != null) {
        classLoader.resetThreadContextLoader();
    }
}

private void addSummaryFormatterIfEnabled(JUnitTest test) {
    if (summary) {
        JUnitTaskMirror.SummaryJUnitResultFormatterMirror f =
            delegate.newSummaryJUnitResultFormatter();
        f.setWithOutAndErr(equalsWithOutAndErr(summaryValue));
        f.setOutput(getDefaultOutput());
        runner.addFormatter(f);
    }
}

private void addConfiguredFormatters(JUnitTest test) {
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

private void restoreSystemProperties(CommandlineJava.SysProperties sysProperties) {
    if (sysProperties != null) {
        sysProperties.restoreSystem();
    }
}