public void run() {
    res = new TestResult();
    addListenersToResult();

    ByteArrayOutputStream errStrm = new ByteArrayOutputStream();
    ByteArrayOutputStream outStrm = new ByteArrayOutputStream();
    setupIOStreams(outStrm, errStrm);

    Test suite = null;
    Throwable exception = null;
    boolean startTestSuiteSuccess = false;

    try {
        suite = createTestSuite();
        if (suite == null && exception == null) {
            exception = new IllegalStateException("Test suite creation failed.");
        }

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
        restoreSystemState();
        handleTestSuiteCompletion(outStrm, errStrm, startTestSuiteSuccess);
    }

    fireEndTestSuite();
    updateReturnCode();
}

private void addListenersToResult() {
    res.addListener(wrapListener(this));
    for (Object formatter : formatters) {
        res.addListener(wrapListener((TestListener) formatter));
    }
}

private Test createTestSuite() throws Throwable {
    try {
        Class<?> testClass = loadTestClass();
        if (methods == null) {
            return createSuiteFromClass(testClass);
        } else {
            return createSuiteFromMethods(testClass);
        }
    } catch (Throwable e) {
        retCode = ERRORS;
        throw e;
    }
}

private Class<?> loadTestClass() throws ClassNotFoundException {
    if (loader == null) {
        return Class.forName(junitTest.getName());
    } else {
        return Class.forName(junitTest.getName(), true, loader);
    }
}

private Test createSuiteFromClass(Class<?> testClass) throws Exception {
    Method suiteMethod = findSuiteMethod(testClass);
    if (suiteMethod != null) {
        return (Test) suiteMethod.invoke(null);
    }

    if (isJUnit4Test(testClass)) {
        return createJUnit4Suite(testClass);
    } else {
        return new TestSuite(testClass);
    }
}

private Method findSuiteMethod(Class<?> testClass) {
    try {
        return testClass.getMethod("suite");
    } catch (NoSuchMethodException e) {
        return null; // No suite method found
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
    Class<?> junit4AdapterClass = loadJUnit4AdapterClass();
    if (methods != null && methods.length > 0) {
        return (Test) junit4AdapterClass
                .getConstructor(Class.class, String[].class)
                .newInstance(testClass, methods);
    } else {
        return (Test) junit4AdapterClass
                .getConstructor(Class.class)
                .newInstance(testClass);
    }
}

private Class<?> loadJUnit4AdapterClass() throws ClassNotFoundException {
    if (loader == null) {
        return Class.forName(JUNIT_4_TEST_ADAPTER);
    } else {
        return Class.forName(JUNIT_4_TEST_ADAPTER, true, loader);
    }
}

private Test createSuiteFromMethods(Class<?> testClass) {
    if (methods.length == 1) {
        return TestSuite.createTest(testClass, methods[0]);
    } else {
        TestSuite suite = new TestSuite(testClass.getName());
        for (String method : methods) {
            suite.addTest(TestSuite.createTest(testClass, method));
        }
        return suite;
    }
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

private void restoreSystemState() {
    if (perm != null) {
        perm.restoreSecurityManager();
    }
    if (savedOut != null) {
        System.setOut(savedOut);
    }
    if (savedErr != null) {
        System.setErr(savedErr);
    }
    closeStreams();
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

private void handleTestSuiteCompletion(ByteArrayOutputStream outStrm, ByteArrayOutputStream errStrm, boolean startTestSuiteSuccess) {
    if (startTestSuiteSuccess) {
        sendOutAndErr(new String(outStrm.toByteArray()), new String(errStrm.toByteArray()));
    }
}

private void updateReturnCode() {
    if (retCode != SUCCESS || junitTest.errorCount() != 0) {
        retCode = ERRORS;
    } else if (junitTest.failureCount() != 0) {
        retCode = FAILURES;
    }
}