public void run() {
    initializeTestResult();
    setupIOStreams();
    Test suite = createTestSuite();
    runTestSuite(suite);
    finalizeTestSuite();
}

private void initializeTestResult() {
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

private Test createTestSuite() {
    Test suite = null;
    try {
        Class testClass = loadTestClass();
        suite = createSuiteFromTestClass(testClass);
    } catch (Throwable e) {
        retCode = ERRORS;
        handleSuiteConstructionException(e);
    }
    return suite;
}

private Class loadTestClass() throws ClassNotFoundException {
    Class testClass = null;
    if (loader == null) {
        testClass = Class.forName(junitTest.getName());
    } else {
        testClass = Class.forName(junitTest.getName(), true, loader);
    }
    return testClass;
}

private Test createSuiteFromTestClass(Class testClass) throws Exception {
    Test suite = null;
    Method suiteMethod = getSuiteMethod(testClass);
    if (suiteMethod != null) {
        suite = (Test) suiteMethod.invoke(null, new Class[0]);
    } else {
        suite = createSuiteFromJUnit4Or3(testClass);
    }
    return suite;
}

private void runTestSuite(Test suite) {
    long start = System.currentTimeMillis();
    fireStartTestSuite();
    if (suite != null) {
        logTestListenerEvent("tests to run: " + suite.countTestCases());
        suite.run(res);
        junitTest.setCounts(res.runCount(), res.failureCount(), res.errorCount());
        junitTest.setRunTime(System.currentTimeMillis() - start);
    }
}

private void finalizeTestSuite() {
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
    fireEndTestSuite();
    if (retCode != SUCCESS || junitTest.errorCount() != 0) {
        retCode = ERRORS;
    } else if (junitTest.failureCount() != 0) {
        retCode = FAILURES;
    }
}