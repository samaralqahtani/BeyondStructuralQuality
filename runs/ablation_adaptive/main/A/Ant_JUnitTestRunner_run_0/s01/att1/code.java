public void run() {
    res = new TestResult();
    addListenersToResult();
    setupIOStreams();

    Test suite = null;
    Throwable exception = null;
    boolean startTestSuiteSuccess = false;

    try {
        suite = getTestSuite();
    } catch (Throwable e) {
        retCode = ERRORS;
        exception = e;
    }

    long start = System.currentTimeMillis();
    startTestSuite(startTestSuiteSuccess, exception, suite);
    endTestSuite(start, suite);
}

private void addListenersToResult() {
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

private Test getTestSuite() throws Exception {
    Class testClass = getTestClass();
    Method suiteMethod = getSuiteMethod(testClass);

    if (suiteMethod != null) {
        return (Test) suiteMethod.invoke(null, new Class[0]);
    } else {
        return getTestSuiteForClass(testClass);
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
    if (methods == null) {
        try {
            return testClass.getMethod("suite", new Class[0]);
        } catch (NoSuchMethodException e) {
            // no appropriate suite method found. We don't report any
            // error here since it might be perfectly normal.
        }
    }
    return null;
}

private Test getTestSuiteForClass(Class testClass) throws Exception {
    if (junit.framework.TestCase.class.isAssignableFrom(testClass)) {
        return getJUnit3TestSuite(testClass);
    } else {
        return getJUnit4TestSuite(testClass);
    }
}

private Test getJUnit3TestSuite(Class testClass) {
    if (methods == null) {
        return new TestSuite(testClass);
    } else if (methods.length == 1) {
        return TestSuite.createTest(testClass, methods[0]);
    } else {
        return createTestSuiteForMethods(testClass);
    }
}

private Test createTestSuiteForMethods(Class testClass) {
    TestSuite testSuite = new TestSuite(testClass.getName());
    for (String method : methods) {
        testSuite.addTest(TestSuite.createTest(testClass, method));
    }
    return testSuite;
}

private Test getJUnit4TestSuite(Class testClass) throws Exception {
    Class junit4TestAdapterClass = getJUnit4TestAdapterClass();
    junit4 = junit4TestAdapterClass != null;

    if (junit4) {
        return createJUnit4TestSuite(testClass, junit4TestAdapterClass);
    } else {
        return getJUnit3TestSuite(testClass);
    }
}

private Class getJUnit4TestAdapterClass() {
    try {
        Class.forName("java.lang.annotation.Annotation");
        if (loader == null) {
            return Class.forName(JUNIT_4_TEST_ADAPTER);
        } else {
            return Class.forName(JUNIT_4_TEST_ADAPTER, true, loader);
        }
    } catch (ClassNotFoundException e) {
        // OK, fall back to JUnit 3.
        return null;
    }
}

private Test createJUnit4TestSuite(Class testClass, Class junit4TestAdapterClass) throws Exception {
    Class[] formalParams;
    Object[] actualParams;
    if (methods != null) {
        formalParams = new Class[]{Class.class, String[].class};
        actualParams = new Object[]{testClass, methods};
    } else {
        formalParams = new Class[]{Class.class};
        actualParams = new Object[]{testClass};
    }
    return (Test) junit4TestAdapterClass.getConstructor(formalParams).newInstance(actualParams);
}

private void startTestSuite(boolean startTestSuiteSuccess, Throwable exception, Test suite) {
    fireStartTestSuite();
    startTestSuiteSuccess = true;
    if (exception != null) {
        handleSuiteConstructionException(exception);
    } else {
        runTestSuite(suite);
    }
}

private void handleSuiteConstructionException(Throwable exception) {
    for (Object formatter : formatters) {
        ((TestListener) formatter).addError(null, exception);
    }
    junitTest.setCounts(1, 0, 1);
    junitTest.setRunTime(0);
}

private void runTestSuite(Test suite) {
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
    }
}

private void endTestSuite(long start, Test suite) {
    junitTest.setRunTime(System.currentTimeMillis() - start);
    fireEndTestSuite();

    if (retCode != SUCCESS || junitTest.errorCount() != 0) {
        retCode = ERRORS;
    } else if (junitTest.failureCount() != 0) {
        retCode = FAILURES;
    }
}