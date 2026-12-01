public void run() {
    res = new TestResult();
    res.addListener(wrapListener(this));
    addFormattersToListeners();
    
    ByteArrayOutputStream errStrm = new ByteArrayOutputStream();
    ByteArrayOutputStream outStrm = new ByteArrayOutputStream();
    setupIOStreams(outStrm, errStrm);

    Test suite = null;
    Throwable exception = null;
    boolean startTestSuiteSuccess = false;

    try {
        suite = createTestSuite();
        exception = getTestSuiteException();
        
        long start = System.currentTimeMillis();
        fireStartTestSuite();
        startTestSuiteSuccess = true;
        
        if (exception != null) {
            handleSuiteConstructionException(exception);
        } else {
            executeTestSuite(suite, start);
        }
    } finally {
        cleanupAfterExecution(startTestSuiteSuccess, outStrm, errStrm);
    }
    
    determineReturnCode();
}

private void addFormattersToListeners() {
    final int size = formatters.size();
    for (int i = 0; i < size; i++) {
        res.addListener(wrapListener((TestListener) formatters.elementAt(i)));
    }
}

private Test createTestSuite() {
    try {
        Class testClass = loadTestClass();
        final boolean testMethodsSpecified = (methods != null);
        
        if (!testMethodsSpecified) {
            Test suite = tryCreateSuiteFromMethod(testClass);
            if (suite != null) {
                return suite;
            }
        }
        
        return createSuiteFromClass(testClass, testMethodsSpecified);
    } catch (Throwable e) {
        retCode = ERRORS;
        return null;
    }
}

private Class loadTestClass() throws ClassNotFoundException {
    if (loader == null) {
        return Class.forName(junitTest.getName());
    } else {
        return Class.forName(junitTest.getName(), true, loader);
    }
}

private Test tryCreateSuiteFromMethod(Class testClass) {
    try {
        Method suiteMethod = testClass.getMethod("suite", new Class[0]);
        return (Test) suiteMethod.invoke(null, new Class[0]);
    } catch (NoSuchMethodException e) {
        return null;
    } catch (Exception e) {
        retCode = ERRORS;
        return null;
    }
}

private Test createSuiteFromClass(Class testClass, boolean testMethodsSpecified) throws Exception {
    if (junit.framework.TestCase.class.isAssignableFrom(testClass)) {
        return createJUnit3Suite(testClass, testMethodsSpecified);
    } else {
        return createJUnit4Suite(testClass, testMethodsSpecified);
    }
}

private Test createJUnit3Suite(Class testClass, boolean testMethodsSpecified) {
    if (!testMethodsSpecified) {
        return new TestSuite(testClass);
    } else if (methods.length == 1) {
        return TestSuite.createTest(testClass, methods[0]);
    } else {
        TestSuite testSuite = new TestSuite(testClass.getName());
        for (int i = 0; i < methods.length; i++) {
            testSuite.addTest(TestSuite.createTest(testClass, methods[i]));
        }
        return testSuite;
    }
}

private Test createJUnit4Suite(Class testClass, boolean testMethodsSpecified) throws Exception {
    Class junit4TestAdapterClass = null;
    boolean useSingleMethodAdapter = false;

    try {
        Class.forName("java.lang.annotation.Annotation");
        if (loader == null) {
            junit4TestAdapterClass = Class.forName(JUNIT_4_TEST_ADAPTER);
            if (testMethodsSpecified) {
                junit4TestAdapterClass = Class.forName(
                    "org.apache.tools.ant.taskdefs.optional.junit.JUnit4TestMethodAdapter");
                useSingleMethodAdapter = true;
            }
        } else {
            junit4TestAdapterClass = Class.forName(JUNIT_4_TEST_ADAPTER, true, loader);
            if (testMethodsSpecified) {
                junit4TestAdapterClass = Class.forName(
                    "org.apache.tools.ant.taskdefs.optional.junit.JUnit4TestMethodAdapter",
                    true, loader);
                useSingleMethodAdapter = true;
            }
        }
    } catch (ClassNotFoundException e) {
        // OK, fall back to JUnit 3.
    }

    junit4 = junit4TestAdapterClass != null;

    if (junit4) {
        Class[] formalParams;
        Object[] actualParams;
        if (useSingleMethodAdapter) {
            formalParams = new Class[] {Class.class, String[].class};
            actualParams = new Object[] {testClass, methods};
        } else {
            formalParams = new Class[] {Class.class};
            actualParams = new Object[] {testClass};
        }
        return (Test) junit4TestAdapterClass.getConstructor(formalParams).newInstance(actualParams);
    } else {
        return createJUnit3Suite(testClass, testMethodsSpecified);
    }
}

private Throwable getTestSuiteException() {
    return null; // This would need to be handled differently in a real implementation
}

private void handleSuiteConstructionException(Throwable exception) {
    final int formatterSize = formatters.size();
    for (int i = 0; i < formatterSize; i++) {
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
        updateTestCounts(suite, start);
    }
}

private void updateTestCounts(Test suite, long start) {
    if (junit4 || suite.getClass().getName().equals(JUNIT_4_TEST_ADAPTER)) {
        int[] cnts = findJUnit4FailureErrorCount(res);
        junitTest.setCounts(res.runCount(), cnts[0], cnts[1]);
    } else {
        junitTest.setCounts(res.runCount(), res.failureCount(), res.errorCount());
    }
    junitTest.setRunTime(System.currentTimeMillis() - start);
}

private void cleanupAfterExecution(boolean startTestSuiteSuccess, 
                                  ByteArrayOutputStream outStrm, 
                                  ByteArrayOutputStream errStrm) {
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
        sendOutAndErr(new String(outStrm.toByteArray()),
                      new String(errStrm.toByteArray()));
    }
}

private void determineReturnCode() {
    // junitTest has the correct counts for JUnit4, while res doesn't
    if (retCode != SUCCESS || junitTest.errorCount() != 0) {
        retCode = ERRORS;
    } else if (junitTest.failureCount() != 0) {
        retCode = FAILURES;
    }
}