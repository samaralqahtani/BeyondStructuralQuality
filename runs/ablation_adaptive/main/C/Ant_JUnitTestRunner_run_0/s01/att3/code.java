public void run() {
    res = new TestResult();
    res.addListener(wrapListener(this));
    addFormattersToResult();

    ByteArrayOutputStream errStrm = new ByteArrayOutputStream();
    ByteArrayOutputStream outStrm = new ByteArrayOutputStream();

    setupIOStreams(outStrm, errStrm);

    Test suite = null;
    Throwable exception = null;
    boolean startTestSuiteSuccess = false;

    try {
        suite = getTestSuite();
        startTestSuiteSuccess = runTestSuite(suite, exception);
    } finally {
        cleanupAfterTest(errStrm, outStrm, startTestSuiteSuccess);
    }
    fireEndTestSuite();
    updateRetCode();
}

private void addFormattersToResult() {
    final int size = formatters.size();
    for (int i = 0; i < size; i++) {
        res.addListener(wrapListener((TestListener) formatters.elementAt(i)));
    }
}

private Test getTestSuite() throws Throwable {
    Test suite = null;
    try {
        Class testClass = getTestClass();
        boolean testMethodsSpecified = (methods != null);
        suite = getSuite(testClass, testMethodsSpecified);
    } catch (Throwable e) {
        retCode = ERRORS;
        throw e;
    }
    return suite;
}

private Class getTestClass() throws ClassNotFoundException {
    if (loader == null) {
        return Class.forName(junitTest.getName());
    } else {
        return Class.forName(junitTest.getName(), true, loader);
    }
}

private Test getSuite(Class testClass, boolean testMethodsSpecified) throws Exception {
    Method suiteMethod = getSuiteMethod(testClass, testMethodsSpecified);
    if (suiteMethod != null) {
        return (Test) suiteMethod.invoke(null, new Class[0]);
    } else {
        return getTestSuiteFromTestClass(testClass, testMethodsSpecified);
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

private boolean runTestSuite(Test suite, Throwable exception) {
    boolean startTestSuiteSuccess = false;
    long start = System.currentTimeMillis();

    fireStartTestSuite();
    startTestSuiteSuccess = true;
    if (exception != null) { // had an exception constructing suite
        handleSuiteConstructionException(exception);
    } else {
        runSuiteAndRecordResult(suite, start);
    }
    return startTestSuiteSuccess;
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
        if (junit4 || suite.getClass().getName().equals(JUNIT_4_TEST_ADAPTER)) {
            int[] cnts = findJUnit4FailureErrorCount(res);
            junitTest.setCounts(res.runCount(), cnts[0], cnts[1]);
        } else {
            junitTest.setCounts(res.runCount(), res.failureCount(), res.errorCount());
        }
        junitTest.setRunTime(System.currentTimeMillis() - start);
    }
}

private void cleanupAfterTest(ByteArrayOutputStream outStrm, ByteArrayOutputStream errStrm, boolean startTestSuiteSuccess) {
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