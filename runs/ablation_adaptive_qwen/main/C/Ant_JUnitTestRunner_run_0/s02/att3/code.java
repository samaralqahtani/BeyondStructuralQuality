public void run() {
    res = new TestResult();
    res.addListener(wrapListener(this));
    addFormattersToListeners();
    
    ByteArrayOutputStream errStrm = new ByteArrayOutputStream();
    ByteArrayOutputStream outStrm = new ByteArrayOutputStream();
    setupIOStreams(outStrm, errStrm);
    
    TestSuiteExecutionData data = new TestSuiteExecutionData();
    
    try {
        data.suite = createTestSuite(data);
        executeTestSuite(data);
    } finally {
        cleanupAfterExecution(data, errStrm, outStrm);
    }
    
    fireEndTestSuite();
    updateReturnCode();
}

private void addFormattersToListeners() {
    final int size = formatters.size();
    for (int i = 0; i < size; i++) {
        res.addListener(wrapListener((TestListener) formatters.elementAt(i)));
    }
}

private Test createTestSuite(TestSuiteExecutionData data) {
    try {
        Class testClass = loadTestClass();
        return buildTestSuite(testClass, data);
    } catch (Throwable e) {
        data.exception = e;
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

private Test buildTestSuite(Class testClass, TestSuiteExecutionData data) throws Exception {
    final boolean testMethodsSpecified = (methods != null);
    
    if (!testMethodsSpecified && !isJUnit4Test(testClass)) {
        Method suiteMethod = getSuiteMethod(testClass);
        if (suiteMethod != null) {
            return (Test) suiteMethod.invoke(null);
        }
    }
    
    return createTestSuiteForClass(testClass, testMethodsSpecified);
}

private Method getSuiteMethod(Class testClass) {
    try {
        return testClass.getMethod("suite", new Class[0]);
    } catch (NoSuchMethodException e) {
        return null;
    }
}

private boolean isJUnit4Test(Class testClass) {
    return junit.framework.TestCase.class.isAssignableFrom(testClass);
}

private Test createTestSuiteForClass(Class testClass, boolean testMethodsSpecified) throws Exception {
    Class junit4TestAdapterClass = null;
    boolean useSingleMethodAdapter = false;
    
    if (!isJUnit4Test(testClass)) {
        junit4TestAdapterClass = getJUnit4AdapterClass(testMethodsSpecified);
        useSingleMethodAdapter = testMethodsSpecified && junit4TestAdapterClass != null;
    }
    
    junit4 = junit4TestAdapterClass != null;
    
    if (junit4) {
        return createJUnit4TestSuite(testClass, junit4TestAdapterClass, useSingleMethodAdapter);
    } else {
        return createJUnit3TestSuite(testClass, testMethodsSpecified);
    }
}

private Class getJUnit4AdapterClass(boolean testMethodsSpecified) {
    try {
        Class.forName("java.lang.annotation.Annotation");
        if (loader == null) {
            if (testMethodsSpecified) {
                return Class.forName(
                    "org.apache.tools.ant.taskdefs.optional.junit.JUnit4TestMethodAdapter");
            } else {
                return Class.forName(JUNIT_4_TEST_ADAPTER);
            }
        } else {
            if (testMethodsSpecified) {
                return Class.forName(
                    "org.apache.tools.ant.taskdefs.optional.junit.JUnit4TestMethodAdapter",
                    true, loader);
            } else {
                return Class.forName(JUNIT_4_TEST_ADAPTER, true, loader);
            }
        }
    } catch (ClassNotFoundException e) {
        return null;
    }
}

private Test createJUnit4TestSuite(Class testClass, Class adapterClass, boolean useSingleMethodAdapter) 
        throws Exception {
    Class[] formalParams;
    Object[] actualParams;
    
    if (useSingleMethodAdapter) {
        formalParams = new Class[] {Class.class, String[].class};
        actualParams = new Object[] {testClass, methods};
    } else {
        formalParams = new Class[] {Class.class};
        actualParams = new Object[] {testClass};
    }
    
    return (Test) adapterClass.getConstructor(formalParams).newInstance(actualParams);
}

private Test createJUnit3TestSuite(Class testClass, boolean testMethodsSpecified) {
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

private void executeTestSuite(TestSuiteExecutionData data) {
    fireStartTestSuite();
    data.startTestSuiteSuccess = true;
    
    long start = System.currentTimeMillis();
    
    if (data.exception != null) {
        handleSuiteConstructionException(data.exception);
        junitTest.setRunTime(0);
    } else {
        try {
            logTestListenerEvent("tests to run: " + data.suite.countTestCases());
            data.suite.run(res);
        } finally {
            updateTestCounts(data);
            junitTest.setRunTime(System.currentTimeMillis() - start);
        }
    }
}

private void handleSuiteConstructionException(Throwable exception) {
    final int formatterSize = formatters.size();
    for (int i = 0; i < formatterSize; i++) {
        ((TestListener) formatters.elementAt(i)).addError(null, exception);
    }
    junitTest.setCounts(1, 0, 1);
}

private void updateTestCounts(TestSuiteExecutionData data) {
    if (junit4 || data.suite.getClass().getName().equals(JUNIT_4_TEST_ADAPTER)) {
        int[] cnts = findJUnit4FailureErrorCount(res);
        junitTest.setCounts(res.runCount(), cnts[0], cnts[1]);
    } else {
        junitTest.setCounts(res.runCount(), res.failureCount(), res.errorCount());
    }
}

private void cleanupAfterExecution(TestSuiteExecutionData data, 
                                  ByteArrayOutputStream errStrm, 
                                  ByteArrayOutputStream outStrm) {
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
    
    if (data.startTestSuiteSuccess) {
        sendOutAndErr(new String(outStrm.toByteArray()),
                      new String(errStrm.toByteArray()));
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

private static class TestSuiteExecutionData {
    Test suite;
    Throwable exception;
    boolean startTestSuiteSuccess = false;
}