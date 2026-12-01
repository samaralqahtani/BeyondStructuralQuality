public void run() {
    initializeTestResult();
    setupIOStreams();

    Test suite = null;
    Throwable exception = null;
    boolean startTestSuiteSuccess = false;

    try {
        suite = createTestSuite();
        if (suite == null && exception == null) {
            exception = new BuildException("Failed to create test suite");
        }

        long startTime = System.currentTimeMillis();
        fireStartTestSuite();
        startTestSuiteSuccess = true;

        if (exception != null) {
            handleSuiteCreationException(exception);
        } else {
            executeTestSuite(suite, startTime);
        }
    } finally {
        cleanupResources(startTestSuiteSuccess);
    }

    fireEndTestSuite();
    determineFinalReturnCode();
}

private void initializeTestResult() {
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

private Test createTestSuite() {
    try {
        Class<?> testClass = loadTestClass();
        if (methods != null) {
            return createTestSuiteForMethods(testClass);
        }
        return createTestSuiteForClass(testClass);
    } catch (Throwable e) {
        retCode = ERRORS;
        return null;
    }
}

private Class<?> loadTestClass() throws ClassNotFoundException {
    if (loader == null) {
        return Class.forName(junitTest.getName());
    }
    return Class.forName(junitTest.getName(), true, loader);
}

private Test createTestSuiteForMethods(Class<?> testClass) throws Exception {
    if (isJUnit4Test(testClass)) {
        return createJUnit4TestSuite(testClass);
    }
    return createJUnit3TestSuiteForMethods(testClass);
}

private Test createTestSuiteForClass(Class<?> testClass) throws Exception {
    Method suiteMethod = findSuiteMethod(testClass);
    if (suiteMethod != null) {
        return (Test) suiteMethod.invoke(null);
    }
    return isJUnit4Test(testClass) ? createJUnit4TestSuite(testClass) : new TestSuite(testClass);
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

private Test createJUnit4TestSuite(Class<?> testClass) throws Exception {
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

private Test createJUnit3TestSuiteForMethods(Class<?> testClass) {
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

private void executeTestSuite(Test suite, long startTime) {
    try {
        logTestListenerEvent("tests to run: " + suite.countTestCases());
        suite.run(res);
    } finally {
        updateTestCounts(suite, startTime);
    }
}

private void updateTestCounts(Test suite, long startTime) {
    if (isJUnit4Suite(suite)) {
        int[] counts = findJUnit4FailureErrorCount(res);
        junitTest.setCounts(res.runCount(), counts[0], counts[1]);
    } else {
        junitTest.setCounts(res.runCount(), res.failureCount(), res.errorCount());
    }
    junitTest.setRunTime(System.currentTimeMillis() - startTime);
}

private boolean isJUnit4Suite(Test suite) {
    return junit4 || suite.getClass().getName().equals(JUNIT_4_TEST_ADAPTER);
}

private void cleanupResources(boolean startTestSuiteSuccess) {
    if (perm != null) {
        perm.restoreSecurityManager();
    }
    restoreSystemStreams();
    closeStreams();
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

private void closeStreams() {
    if (systemError != null) {
        systemError.close();
        systemError = null;
    }
    if (systemOut != null) {
        systemOut.close();
        systemOut = null;
    }
}

private void determineFinalReturnCode() {
    if (retCode != SUCCESS || junitTest.errorCount() > 0) {
        retCode = ERRORS;
    } else if (junitTest.failureCount() > 0) {
        retCode = FAILURES;
    }
}