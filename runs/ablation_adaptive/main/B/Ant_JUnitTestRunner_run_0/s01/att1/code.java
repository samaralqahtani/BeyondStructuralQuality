public void run() {
    setupTestResult();
    setupIOStreams();
    Test suite = null;
    Throwable exception = null;
    boolean startTestSuiteSuccess = false;

    try {
        suite = getTestSuite();
        startTestSuiteSuccess = runTestSuite(suite);
    } catch (Throwable e) {
        handleSuiteConstructionException(e);
    } finally {
        cleanupAfterRun(startTestSuiteSuccess);
    }

    fireEndTestSuite();
    updateRetCode();
}

private void setupTestResult() {
    res = new TestResult();
    res.addListener(wrapListener(this));
    final int size = formatters.size();
    for (int i = 0; i < size; i++) {
        res.addListener(wrapListener((TestListener) formatters.elementAt(i)));
    }
}

private void setupIOStreams() {
    ByteArrayOutputStream errStrm = new ByteArrayOutputStream();
    ByteArrayOutputStream outStrm = new ByteArrayOutputStream();
    setupIOStreams(outStrm, errStrm);
}

private Test getTestSuite() throws Exception {
    Class testClass = getTestClass();
    boolean testMethodsSpecified = (methods != null);
    Method suiteMethod = getSuiteMethod(testClass, testMethodsSpecified);
    if (suiteMethod != null) {
        return (Test) suiteMethod.invoke(null, new Class[0]);
    } else {
        return getJUnit4Or3Test(testClass, testMethodsSpecified);
    }
}

private Class getTestClass() throws ClassNotFoundException {
    if (loader == null) {
        return Class.forName(junitTest.getName());
    } else {
        return Class.forName(junitTest.getName(), true, loader);
    }
}

private Method getSuiteMethod(Class testClass, boolean testMethodsSpecified) {
    if (!testMethodsSpecified) {
        try {
            return testClass.getMethod("suite", new Class[0]);
        } catch (NoSuchMethodException e) {
            // no appropriate suite method found. We don't report any error here since it might be perfectly normal.
        }
    }
    return null;
}

private Test getJUnit4Or3Test(Class testClass, boolean testMethodsSpecified) throws Exception {
    Class junit4TestAdapterClass = getJUnit4TestAdapterClass(testClass, testMethodsSpecified);
    junit4 = junit4TestAdapterClass != null;
    if (junit4) {
        return getJUnit4Test(testClass, junit4TestAdapterClass, testMethodsSpecified);
    } else {
        return getJUnit3Test(testClass, testMethodsSpecified);
    }
}

private Class getJUnit4TestAdapterClass(Class testClass, boolean testMethodsSpecified) throws ClassNotFoundException {
    // implementation omitted for brevity
}

private Test getJUnit4Test(Class testClass, Class junit4TestAdapterClass, boolean testMethodsSpecified) throws Exception {
    // implementation omitted for brevity
}

private Test getJUnit3Test(Class testClass, boolean testMethodsSpecified) {
    // implementation omitted for brevity
}

private boolean runTestSuite(Test suite) {
    long start = System.currentTimeMillis();
    fireStartTestSuite();
    if (suite != null) {
        logTestListenerEvent("tests to run: " + suite.countTestCases());
        suite.run(res);
        updateTestCounts(suite, start);
        return true;
    }
    return false;
}

private void updateTestCounts(Test suite, long start) {
    if (junit4 || suite.getClass().getName().equals(JUNIT_4_TEST_ADAPTER)) {
        int[] cnts = findJUnit4FailureErrorCount(res);
        junitTest.setCounts(res.runCount(), cnts[0], cnts[1]);
    } else {
        junitTest.setCounts(res.runCount(), res.failureCount(), res.errorCount());
    }
    junitTest.setRunTime(System.currentTimeMillis() - start);
}

private void handleSuiteConstructionException(Throwable e) {
    retCode = ERRORS;
    final int formatterSize = formatters.size();
    for (int i = 0; i < formatterSize; i++) {
        ((TestListener) formatters.elementAt(i)).addError(null, e);
    }
    junitTest.setCounts(1, 0, 1);
    junitTest.setRunTime(0);
}

private void cleanupAfterRun(boolean startTestSuiteSuccess) {
    if (perm != null) {
        perm.restoreSecurityManager();
    }
    if (savedOut != null) {
        System.setOut(savedOut);
    }
    if (savedErr != null) {
        System.setErr(savedErr);
    }

    systemError.close();
    systemError = null;
    systemOut.close();
    systemOut = null;
    if (startTestSuiteSuccess) {
        sendOutAndErr(new String(outStrm.toByteArray()), new String(errStrm.toByteArray()));
    }
}

private void updateRetCode() {
    if (retCode != SUCCESS || junitTest.errorCount() != 0) {
        retCode = ERRORS;
    } else if (junitTest.failureCount() != 0) {
        retCode = FAILURES;
    }
}