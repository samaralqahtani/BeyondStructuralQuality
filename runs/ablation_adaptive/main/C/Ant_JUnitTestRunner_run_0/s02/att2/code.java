public void run() {
    setupTestResult();
    setupIOStreams();

    Test suite = null;
    Throwable exception = null;
    boolean startTestSuiteSuccess = false;

    try {
        suite = getTestSuite();
        startTestSuiteSuccess = runTestSuite(suite, exception);
    } catch (Throwable e) {
        retCode = ERRORS;
        exception = e;
    } finally {
        cleanupAfterTest(startTestSuiteSuccess);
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
    Method suiteMethod = getSuiteMethod(testClass);
    return getTestSuite(testClass, suiteMethod);
}

private Class getTestClass() throws ClassNotFoundException {
    if (loader == null) {
        return Class.forName(junitTest.getName());
    } else {
        return Class.forName(junitTest.getName(), true, loader);
    }
}

private Method getSuiteMethod(Class testClass) {
    try {
        return testClass.getMethod("suite", new Class[0]);
    } catch (NoSuchMethodException e) {
        return null;
    }
}

private Test getTestSuite(Class testClass, Method suiteMethod) throws Exception {
    if (suiteMethod != null) {
        return (Test) suiteMethod.invoke(null, new Class[0]);
    } else {
        return getJUnit4TestSuite(testClass);
    }
}

private Test getJUnit4TestSuite(Class testClass) throws Exception {
    // ... existing logic to get JUnit 4 test suite ...
}

private boolean runTestSuite(Test suite, Throwable exception) {
    long start = System.currentTimeMillis();
    fireStartTestSuite();
    if (exception != null) {
        handleSuiteConstructionException(exception);
        return false;
    } else {
        runSuiteAndRecordResult(suite, start);
        return true;
    }
}

private void handleSuiteConstructionException(Throwable exception) {
    final int formatterSize = formatters.size();
    for (int i = 0; i < formatterSize; i++) {
        ((TestListener) formatters.elementAt(i)).addError(null, exception);
    }
    junitTest.setCounts(1, 0, 1);
    junitTest.setRunTime(0);
}

private void runSuiteAndRecordResult(Test suite, long start) {
    try {
        logTestListenerEvent("tests to run: " + suite.countTestCases());
        suite.run(res);
    } finally {
        recordTestResult(suite, start);
    }
}

private void recordTestResult(Test suite, long start) {
    if (junit4 || suite.getClass().getName().equals(JUNIT_4_TEST_ADAPTER)) {
        int[] cnts = findJUnit4FailureErrorCount(res);
        junitTest.setCounts(res.runCount(), cnts[0], cnts[1]);
    } else {
        junitTest.setCounts(res.runCount(), res.failureCount(), res.errorCount());
    }
    junitTest.setRunTime(System.currentTimeMillis() - start);
}

private void cleanupAfterTest(boolean startTestSuiteSuccess) {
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