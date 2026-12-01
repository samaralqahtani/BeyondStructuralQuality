public void run() {
    initializeTestResult();
    setupIOStreams();

    Test suite = null;
    Throwable exception = null;

    try {
        suite = createTestSuite();
        if (suite == null && exception == null) {
            exception = new IllegalStateException("Failed to create test suite.");
        }

        fireStartTestSuite();
        if (exception != null) {
            handleSuiteCreationException(exception);
        } else {
            executeTestSuite(suite);
        }
    } catch (Throwable e) {
        retCode = ERRORS;
        exception = e;
    } finally {
        cleanupAfterTestRun();
    }

    fireEndTestSuite();
    updateReturnCode();
}

private void initializeTestResult() {
    res = new TestResult();
    res.addListener(wrapListener(this));
    for (int i = 0; i < formatters.size(); i++) {
        res.addListener(wrapListener((TestListener) formatters.elementAt(i)));
    }
}

private void setupIOStreams() {
    ByteArrayOutputStream errStrm = new ByteArrayOutputStream();
    ByteArrayOutputStream outStrm = new ByteArrayOutputStream();
    setupIOStreams(outStrm, errStrm);
}

private Test createTestSuite() throws Exception {
    Class testClass = loadTestClass();
    if (testClass == null) {
        return null;
    }

    Method suiteMethod = findSuiteMethod(testClass);
    if (suiteMethod != null) {
        return (Test) suiteMethod.invoke(null, (Object[]) null);
    }

    return createSuiteFromTestClass(testClass);
}

private Class loadTestClass() throws ClassNotFoundException {
    if (loader == null) {
        return Class.forName(junitTest.getName());
    } else {
        return Class.forName(junitTest.getName(), true, loader);
    }
}

private Method findSuiteMethod(Class testClass) {
    try {
        return testClass.getMethod("suite", new Class[0]);
    } catch (NoSuchMethodException e) {
        return null; // No suite method found, proceed with other options.
    }
}

private Test createSuiteFromTestClass(Class testClass) throws Exception {
    if (junit.framework.TestCase.class.isAssignableFrom(testClass)) {
        return createJUnit3Suite(testClass);
    } else {
        return createJUnit4Suite(testClass);
    }
}

private Test createJUnit3Suite(Class testClass) {
    if (methods == null) {
        return new TestSuite(testClass);
    } else if (methods.length == 1) {
        return TestSuite.createTest(testClass, methods[0]);
    } else {
        TestSuite suite = new TestSuite(testClass.getName());
        for (int i = 0; i < methods.length; i++) {
            suite.addTest(TestSuite.createTest(testClass, methods[i]));
        }
        return suite;
    }
}

private Test createJUnit4Suite(Class testClass) throws Exception {
    Class junit4TestAdapterClass = loadJUnit4AdapterClass();
    if (junit4TestAdapterClass == null) {
        return null; // Fallback to JUnit 3 if JUnit 4 is not available.
    }

    Object[] params = methods == null
        ? new Object[]{testClass}
        : new Object[]{testClass, methods};
    Class[] paramTypes = methods == null
        ? new Class[]{Class.class}
        : new Class[]{Class.class, String[].class};

    return (Test) junit4TestAdapterClass.getConstructor(paramTypes).newInstance(params);
}

private Class loadJUnit4AdapterClass() {
    try {
        Class.forName("java.lang.annotation.Annotation"); // Ensure JDK 5+
        return loader == null
            ? Class.forName(JUNIT_4_TEST_ADAPTER)
            : Class.forName(JUNIT_4_TEST_ADAPTER, true, loader);
    } catch (ClassNotFoundException e) {
        return null; // JUnit 4 not available.
    }
}

private void handleSuiteCreationException(Throwable exception) {
    for (int i = 0; i < formatters.size(); i++) {
        ((TestListener) formatters.elementAt(i)).addError(null, exception);
    }
    junitTest.setCounts(1, 0, 1);
    junitTest.setRunTime(0);
}

private void executeTestSuite(Test suite) {
    long startTime = System.currentTimeMillis();
    try {
        logTestListenerEvent("tests to run: " + suite.countTestCases());
        suite.run(res);
    } finally {
        updateTestCounts(suite);
        junitTest.setRunTime(System.currentTimeMillis() - startTime);
    }
}

private void updateTestCounts(Test suite) {
    if (junit4 || suite.getClass().getName().equals(JUNIT_4_TEST_ADAPTER)) {
        int[] counts = findJUnit4FailureErrorCount(res);
        junitTest.setCounts(res.runCount(), counts[0], counts[1]);
    } else {
        junitTest.setCounts(res.runCount(), res.failureCount(), res.errorCount());
    }
}

private void cleanupAfterTestRun() {
    if (perm != null) {
        perm.restoreSecurityManager();
    }
    restoreSystemStreams();
    closeStreams();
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

private void updateReturnCode() {
    if (retCode != SUCCESS || junitTest.errorCount() != 0) {
        retCode = ERRORS;
    } else if (junitTest.failureCount() != 0) {
        retCode = FAILURES;
    }
}