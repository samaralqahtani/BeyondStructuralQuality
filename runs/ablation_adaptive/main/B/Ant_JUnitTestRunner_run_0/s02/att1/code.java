public void run() {
    setupTestResult();
    setupIOStreams();
    Test suite = null;
    Throwable exception = null;
    boolean startTestSuiteSuccess = false;

    try {
        suite = createTestSuite();
        startTestSuiteSuccess = runTestSuite(suite);
    } catch (Throwable e) {
        handleSuiteCreationException(e);
    } finally {
        cleanupAfterTest(startTestSuiteSuccess);
    }
    updateRetCode();
}

private void setupTestResult() {
    res = new TestResult();
    res.addListener(wrapListener(this));
    for (Object formatter : formatters) {
        res.addListener(wrapListener((TestListener) formatter));
    }
}

private void setupIOStreams() {
    ByteArrayOutputStream errStrm = new ByteArrayOutputStream();
    ByteArrayOutputStream outStrm = new ByteArrayOutputStream();
    setupIOStreams(outStrm, errStrm);
}

private Test createTestSuite() throws Exception {
    Class testClass = getTestClass();
    Method suiteMethod = getSuiteMethod(testClass);
    if (suiteMethod != null) {
        return (Test) suiteMethod.invoke(null, new Class[0]);
    } else {
        return createTestSuiteFromTestClass(testClass);
    }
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

private Test createTestSuiteFromTestClass(Class testClass) throws Exception {
    if (junit.framework.TestCase.class.isAssignableFrom(testClass)) {
        return new TestSuite(testClass);
    } else {
        return createJUnit4TestSuite(testClass);
    }
}

private Test createJUnit4TestSuite(Class testClass) throws Exception {
    Class junit4TestAdapterClass = getJUnit4TestAdapterClass();
    junit4 = junit4TestAdapterClass != null;
    if (junit4) {
        return createJUnit4TestAdapter(testClass, junit4TestAdapterClass);
    } else {
        return new TestSuite(testClass);
    }
}

private Class getJUnit4TestAdapterClass() throws ClassNotFoundException {
    try {
        Class.forName("java.lang.annotation.Annotation");
        if (loader == null) {
            return Class.forName(JUNIT_4_TEST_ADAPTER);
        } else {
            return Class.forName(JUNIT_4_TEST_ADAPTER, true, loader);
        }
    } catch (ClassNotFoundException e) {
        return null;
    }
}

private Test createJUnit4TestAdapter(Class testClass, Class junit4TestAdapterClass) throws Exception {
    Class[] formalParams = new Class[] {Class.class};
    Object[] actualParams = new Object[] {testClass};
    return (Test) junit4TestAdapterClass.getConstructor(formalParams).newInstance(actualParams);
}

private boolean runTestSuite(Test suite) {
    long start = System.currentTimeMillis();
    fireStartTestSuite();
    if (suite != null) {
        logTestListenerEvent("tests to run: " + suite.countTestCases());
        suite.run(res);
        updateTestCounts(start, suite);
        return true;
    }
    return false;
}

private void updateTestCounts(long start, Test suite) {
    if (junit4 || suite.getClass().getName().equals(JUNIT_4_TEST_ADAPTER)) {
        int[] cnts = findJUnit4FailureErrorCount(res);
        junitTest.setCounts(res.runCount(), cnts[0], cnts[1]);
    } else {
        junitTest.setCounts(res.runCount(), res.failureCount(), res.errorCount());
    }
    junitTest.setRunTime(System.currentTimeMillis() - start);
}

private void handleSuiteCreationException(Throwable e) {
    retCode = ERRORS;
    for (Object formatter : formatters) {
        ((TestListener) formatter).addError(null, e);
    }
    junitTest.setCounts(1, 0, 1);
    junitTest.setRunTime(0);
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
    fireEndTestSuite();
}

private void updateRetCode() {
    if (retCode != SUCCESS || junitTest.errorCount() != 0) {
        retCode = ERRORS;
    } else if (junitTest.failureCount() != 0) {
        retCode = FAILURES;
    }
}