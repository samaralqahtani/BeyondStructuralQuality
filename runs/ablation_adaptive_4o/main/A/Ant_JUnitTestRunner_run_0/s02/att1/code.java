public void run() {
    res = new TestResult();
    addListeners();
    setupIOStreams();

    Test suite = null;
    Throwable exception = null;
    boolean startTestSuiteSuccess = false;

    try {
        suite = createTestSuite();
        long start = System.currentTimeMillis();

        fireStartTestSuite();
        startTestSuiteSuccess = true;

        if (exception != null) {
            handleSuiteCreationException(exception);
        } else {
            executeTestSuite(suite, start);
        }
    } catch (Throwable e) {
        retCode = ERRORS;
        exception = e;
    } finally {
        cleanupResources(startTestSuiteSuccess);
    }

    fireEndTestSuite();
    updateReturnCode();
}

private void addListeners() {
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
    Class<?> testClass = loadTestClass();
    if (methods != null) {
        return createSuiteForMethods(testClass);
    }
    return createSuiteForClass(testClass);
}

private Class<?> loadTestClass() throws ClassNotFoundException {
    if (loader == null) {
        return Class.forName(junitTest.getName());
    }
    return Class.forName(junitTest.getName(), true, loader);
}

private Test createSuiteForMethods(Class<?> testClass) throws Exception {
    if (isJUnit4Test(testClass)) {
        return createJUnit4Suite(testClass);
    }
    return createJUnit3SuiteForMethods(testClass);
}

private Test createSuiteForClass(Class<?> testClass) throws Exception {
    Method suiteMethod = findSuiteMethod(testClass);
    if (suiteMethod != null) {
        return (Test) suiteMethod.invoke(null);
    }
    if (isJUnit4Test(testClass)) {
        return createJUnit4Suite(testClass);
    }
    return new TestSuite(testClass);
}

private Method findSuiteMethod(Class<?> testClass) {
    try {
        return testClass.getMethod("suite");
    } catch (NoSuchMethodException e) {
        return null;
    }
}

private boolean isJUnit4Test(Class<?> testClass) {
    try {
        Class.forName("java.lang.annotation.Annotation");
        return !junit.framework.TestCase.class.isAssignableFrom(testClass);
    } catch (ClassNotFoundException e) {
        return false;
    }
}

private Test createJUnit4Suite(Class<?> testClass) throws Exception {
    Class<?> adapterClass = loadJUnit4AdapterClass();
    if (methods != null) {
        return (Test) adapterClass.getConstructor(Class.class, String[].class)
                .newInstance(testClass, methods);
    }
    return (Test) adapterClass.getConstructor(Class.class).newInstance(testClass);
}

private Class<?> loadJUnit4AdapterClass() throws ClassNotFoundException {
    if (loader == null) {
        return Class.forName(JUNIT_4_TEST_ADAPTER);
    }
    return Class.forName(JUNIT_4_TEST_ADAPTER, true, loader);
}

private Test createJUnit3SuiteForMethods(Class<?> testClass) {
    if (methods.length == 1) {
        return TestSuite.createTest(testClass, methods[0]);
    }
    TestSuite suite = new TestSuite(testClass.getName());
    for (String method : methods) {
        suite.addTest(TestSuite.createTest(testClass, method));
    }
    return suite;
}

private void handleSuiteCreationException(Throwable exception) {
    for (Object formatter : formatters) {
        ((TestListener) formatter).addError(null, exception);
    }
    junitTest.setCounts(1, 0, 1);
    junitTest.setRunTime(0);
}

private void executeTestSuite(Test suite, long start) {
    try {
        logTestListenerEvent("tests to run: " + suite.countTestCases());
        suite.run(res);
    } finally {
        updateTestCounts(suite);
        junitTest.setRunTime(System.currentTimeMillis() - start);
    }
}

private void updateTestCounts(Test suite) {
    if (isJUnit4Suite(suite)) {
        int[] counts = findJUnit4FailureErrorCount(res);
        junitTest.setCounts(res.runCount(), counts[0], counts[1]);
    } else {
        junitTest.setCounts(res.runCount(), res.failureCount(), res.errorCount());
    }
}

private boolean isJUnit4Suite(Test suite) {
    return junit4 || suite.getClass().getName().equals(JUNIT_4_TEST_ADAPTER);
}

private void cleanupResources(boolean startTestSuiteSuccess) {
    if (perm != null) {
        perm.restoreSecurityManager();
    }
    restoreSystemStreams();
    closeIOStreams();
    if (startTestSuiteSuccess) {
        sendOutAndErr(new String(outStrm.toByteArray()), new String(errStrm.toByteArray()));
    }
}

private void restoreSystemStreams() {
    if (savedOut != null) {
        System.setOut(savedOut);
    }
    if (savedErr != null) {
        System.setErr(savedErr);
    }
}

private void closeIOStreams() {
    if (systemError != null) {
        systemError.close();
        systemError = null;
    }
    if (systemOut != null) {
        systemOut.close();
        systemOut = null;
    }
}

private void updateReturnCode() {
    if (retCode != SUCCESS || junitTest.errorCount() != 0) {
        retCode = ERRORS;
    } else if (junitTest.failureCount() != 0) {
        retCode = FAILURES;
    }
}