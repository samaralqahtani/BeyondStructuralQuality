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
            exception = new BuildException("Failed to create test suite.");
        }

        long start = System.currentTimeMillis();
        fireStartTestSuite();
        startTestSuiteSuccess = true;

        if (exception != null) {
            handleSuiteCreationError(exception);
        } else {
            executeTestSuite(suite, start);
        }
    } catch (Throwable e) {
        retCode = ERRORS;
        exception = e;
    } finally {
        restoreSystemStreams();
        closeStreams();
        if (startTestSuiteSuccess) {
            sendOutAndErr(new String(outStrm.toByteArray()), new String(errStrm.toByteArray()));
        }
    }

    fireEndTestSuite();
    updateReturnCode();
}

private void addListenersToResult() {
    res.addListener(wrapListener(this));
    for (int i = 0; i < formatters.size(); i++) {
        res.addListener(wrapListener((TestListener) formatters.elementAt(i)));
    }
}

private Test createTestSuite() throws Throwable {
    try {
        Class testClass = loadTestClass();
        if (methods != null) {
            return createTestSuiteForMethods(testClass);
        }
        Method suiteMethod = findSuiteMethod(testClass);
        if (suiteMethod != null) {
            return (Test) suiteMethod.invoke(null, new Object[0]);
        }
        return createTestSuiteForClass(testClass);
    } catch (Throwable e) {
        retCode = ERRORS;
        throw e;
    }
}

private Class loadTestClass() throws ClassNotFoundException {
    if (loader == null) {
        return Class.forName(junitTest.getName());
    }
    return Class.forName(junitTest.getName(), true, loader);
}

private Method findSuiteMethod(Class testClass) {
    try {
        return testClass.getMethod("suite", new Class[0]);
    } catch (NoSuchMethodException e) {
        return null;
    }
}

private Test createTestSuiteForMethods(Class testClass) throws Exception {
    if (methods.length == 1) {
        return TestSuite.createTest(testClass, methods[0]);
    }
    TestSuite testSuite = new TestSuite(testClass.getName());
    for (int i = 0; i < methods.length; i++) {
        testSuite.addTest(TestSuite.createTest(testClass, methods[i]));
    }
    return testSuite;
}

private Test createTestSuiteForClass(Class testClass) throws Exception {
    if (junit.framework.TestCase.class.isAssignableFrom(testClass)) {
        return new TestSuite(testClass);
    }
    return createJUnit4TestSuite(testClass);
}

private Test createJUnit4TestSuite(Class testClass) throws Exception {
    Class junit4TestAdapterClass = loadJUnit4AdapterClass();
    if (junit4TestAdapterClass != null) {
        junit4 = true;
        return instantiateJUnit4Adapter(junit4TestAdapterClass, testClass);
    }
    return new TestSuite(testClass);
}

private Class loadJUnit4AdapterClass() {
    try {
        Class.forName("java.lang.annotation.Annotation");
        if (loader == null) {
            return Class.forName(JUNIT_4_TEST_ADAPTER);
        }
        return Class.forName(JUNIT_4_TEST_ADAPTER, true, loader);
    } catch (ClassNotFoundException e) {
        return null;
    }
}

private Test instantiateJUnit4Adapter(Class adapterClass, Class testClass) throws Exception {
    if (methods != null) {
        return (Test) adapterClass.getConstructor(new Class[]{Class.class, String[].class})
                .newInstance(new Object[]{testClass, methods});
    }
    return (Test) adapterClass.getConstructor(new Class[]{Class.class})
            .newInstance(new Object[]{testClass});
}

private void handleSuiteCreationError(Throwable exception) {
    for (int i = 0; i < formatters.size(); i++) {
        ((TestListener) formatters.elementAt(i)).addError(null, exception);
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
    if (junit4 || suite.getClass().getName().equals(JUNIT_4_TEST_ADAPTER)) {
        int[] counts = findJUnit4FailureErrorCount(res);
        junitTest.setCounts(res.runCount(), counts[0], counts[1]);
    } else {
        junitTest.setCounts(res.runCount(), res.failureCount(), res.errorCount());
    }
}

private void restoreSystemStreams() {
    if (perm != null) {
        perm.restoreSecurityManager();
    }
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