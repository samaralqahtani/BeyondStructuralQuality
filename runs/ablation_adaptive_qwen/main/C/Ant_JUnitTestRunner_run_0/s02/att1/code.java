public void run() {
    res = new TestResult();
    res.addListener(wrapListener(this));
    addFormattersToListeners();
    
    ByteArrayOutputStream errStrm = new ByteArrayOutputStream();
    ByteArrayOutputStream outStrm = new ByteArrayOutputStream();
    setupIOStreams(outStrm, errStrm);
    
    TestSuiteExecutionData data = new TestSuiteExecutionData();
    boolean startTestSuiteSuccess = false;
    
    try {
        data.suite = createTestSuite(data);
        long start = System.currentTimeMillis();
        
        fireStartTestSuite();
        startTestSuiteSuccess = true;
        
        executeTestSuite(data);
        updateTestResults(data, start);
        
    } catch (Throwable e) {
        handleTestConstructionException(e);
    } finally {
        cleanupAndSendResults(startTestSuiteSuccess, outStrm, errStrm);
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

private Test createTestSuite(TestSuiteExecutionData data) throws Exception {
    Class testClass = loadTestClass();
    final boolean testMethodsSpecified = (methods != null);
    
    if (!testMethodsSpecified && hasSuiteMethod(testClass, data)) {
        return (Test) data.suiteMethod.invoke(null, new Class[0]);
    }
    
    return createTestSuiteFromTestClass(testClass, testMethodsSpecified);
}

private Class loadTestClass() throws ClassNotFoundException {
    if (loader == null) {
        return Class.forName(junitTest.getName());
    } else {
        return Class.forName(junitTest.getName(), true, loader);
    }
}

private boolean hasSuiteMethod(Class testClass, TestSuiteExecutionData data) {
    try {
        data.suiteMethod = testClass.getMethod("suite", new Class[0]);
        return true;
    } catch (NoSuchMethodException e) {
        return false;
    }
}

private Test createTestSuiteFromTestClass(Class testClass, boolean testMethodsSpecified) 
        throws Exception {
    
    if (shouldUseJUnit4(testClass)) {
        return createJUnit4TestSuite(testClass, testMethodsSpecified);
    } else {
        return createJUnit3TestSuite(testClass, testMethodsSpecified);
    }
}

private boolean shouldUseJUnit4(Class testClass) {
    if (junit.framework.TestCase.class.isAssignableFrom(testClass)) {
        return false;
    }
    
    try {
        Class.forName("java.lang.annotation.Annotation");
        return true;
    } catch (ClassNotFoundException e) {
        return false;
    }
}

private Test createJUnit4TestSuite(Class testClass, boolean testMethodsSpecified) 
        throws Exception {
    
    Class junit4TestAdapterClass = loadJUnit4AdapterClass(testMethodsSpecified);
    junit4 = true;
    
    if (testMethodsSpecified && isTestMethodAdapterAvailable()) {
        Class[] formalParams = new Class[] {Class.class, String[].class};
        Object[] actualParams = new Object[] {testClass, methods};
        return (Test) junit4TestAdapterClass.getConstructor(formalParams)
                                           .newInstance(actualParams);
    } else {
        Class[] formalParams = new Class[] {Class.class};
        Object[] actualParams = new Object[] {testClass};
        return (Test) junit4TestAdapterClass.getConstructor(formalParams)
                                           .newInstance(actualParams);
    }
}

private Class loadJUnit4AdapterClass(boolean testMethodsSpecified) throws Exception {
    if (testMethodsSpecified) {
        if (loader == null) {
            return Class.forName("org.apache.tools.ant.taskdefs.optional.junit.JUnit4TestMethodAdapter");
        } else {
            return Class.forName("org.apache.tools.ant.taskdefs.optional.junit.JUnit4TestMethodAdapter", true, loader);
        }
    } else {
        if (loader == null) {
            return Class.forName(JUNIT_4_TEST_ADAPTER);
        } else {
            return Class.forName(JUNIT_4_TEST_ADAPTER, true, loader);
        }
    }
}

private boolean isTestMethodAdapterAvailable() {
    try {
        if (loader == null) {
            Class.forName("org.apache.tools.ant.taskdefs.optional.junit.JUnit4TestMethodAdapter");
        } else {
            Class.forName("org.apache.tools.ant.taskdefs.optional.junit.JUnit4TestMethodAdapter", true, loader);
        }
        return true;
    } catch (ClassNotFoundException e) {
        return false;
    }
}

private Test createJUnit3TestSuite(Class testClass, boolean testMethodsSpecified) {
    junit4 = false;
    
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
    logTestListenerEvent("tests to run: " + data.suite.countTestCases());
    data.suite.run(res);
}

private void updateTestResults(TestSuiteExecutionData data, long start) {
    if (junit4 || data.suite.getClass().getName().equals(JUNIT_4_TEST_ADAPTER)) {
        int[] cnts = findJUnit4FailureErrorCount(res);
        junitTest.setCounts(res.runCount(), cnts[0], cnts[1]);
    } else {
        junitTest.setCounts(res.runCount(), res.failureCount(), res.errorCount());
    }
    junitTest.setRunTime(System.currentTimeMillis() - start);
}

private void handleTestConstructionException(Throwable e) {
    retCode = ERRORS;
    final int formatterSize = formatters.size();
    for (int i = 0; i < formatterSize; i++) {
        ((TestListener) formatters.elementAt(i)).addError(null, e);
    }
    junitTest.setCounts(1, 0, 1);
    junitTest.setRunTime(0);
}

private void cleanupAndSendResults(boolean startTestSuiteSuccess, 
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
    
    try {
        systemError.close();
    } catch (Exception e) {
        // Ignore
    }
    systemError = null;
    
    try {
        systemOut.close();
    } catch (Exception e) {
        // Ignore
    }
    systemOut = null;
    
    if (startTestSuiteSuccess) {
        sendOutAndErr(new String(outStrm.toByteArray()),
                      new String(errStrm.toByteArray()));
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
    public Test suite;
    public Method suiteMethod;
}