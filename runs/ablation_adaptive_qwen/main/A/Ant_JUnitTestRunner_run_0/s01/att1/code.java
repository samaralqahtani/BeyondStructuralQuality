public void run() {
    res = new TestResult();
    res.addListener(wrapListener(this));
    
    // Add formatter listeners
    addFormatterListeners();
    
    ByteArrayOutputStream errStrm = new ByteArrayOutputStream();
    ByteArrayOutputStream outStrm = new ByteArrayOutputStream();
    setupIOStreams(outStrm, errStrm);
    
    TestSuiteExecutionResult executionResult = executeTestSuite();
    
    cleanupAndReport(executionResult, outStrm, errStrm);
}

private void addFormatterListeners() {
    final int size = formatters.size();
    for (int i = 0; i < size; i++) {
        res.addListener(wrapListener((TestListener) formatters.elementAt(i)));
    }
}

private TestSuiteExecutionResult executeTestSuite() {
    TestSuiteExecutionResult result = new TestSuiteExecutionResult();
    
    try {
        result.suite = createTestSuite();
        
        if (result.suite == null) {
            result.retCode = ERRORS;
            result.exception = new RuntimeException("Failed to create test suite");
        } else {
            executeSuite(result);
        }
    } catch (Throwable e) {
        result.retCode = ERRORS;
        result.exception = e;
    }
    
    return result;
}

private Test createTestSuite() throws Exception {
    Class<?> testClass = loadTestClass();
    
    if (!shouldUseCustomSuiteMethod()) {
        return createSuiteFromTestClass(testClass);
    }
    
    Method suiteMethod = getSuiteMethod(testClass);
    return suiteMethod != null ? invokeSuiteMethod(suiteMethod) : createSuiteFromTestClass(testClass);
}

private Class<?> loadTestClass() throws ClassNotFoundException {
    return loader == null ? 
        Class.forName(junitTest.getName()) : 
        Class.forName(junitTest.getName(), true, loader);
}

private boolean shouldUseCustomSuiteMethod() {
    return methods == null;
}

private Method getSuiteMethod(Class<?> testClass) {
    try {
        return testClass.getMethod("suite", new Class[0]);
    } catch (NoSuchMethodException e) {
        return null;
    }
}

private Test invokeSuiteMethod(Method suiteMethod) throws Exception {
    return (Test) suiteMethod.invoke(null, new Class[0]);
}

private Test createSuiteFromTestClass(Class<?> testClass) throws Exception {
    if (isJUnit3TestCase(testClass)) {
        return createJUnit3Suite(testClass);
    } else {
        return createJUnit4Suite(testClass);
    }
}

private boolean isJUnit3TestCase(Class<?> testClass) {
    return junit.framework.TestCase.class.isAssignableFrom(testClass);
}

private Test createJUnit3Suite(Class<?> testClass) {
    if (methods == null) {
        return new TestSuite(testClass);
    } else if (methods.length == 1) {
        return TestSuite.createTest(testClass, methods[0]);
    } else {
        return createMultipleMethodSuite(testClass);
    }
}

private TestSuite createMultipleMethodSuite(Class<?> testClass) {
    TestSuite testSuite = new TestSuite(testClass.getName());
    for (String method : methods) {
        testSuite.addTest(TestSuite.createTest(testClass, method));
    }
    return testSuite;
}

private Test createJUnit4Suite(Class<?> testClass) throws Exception {
    Class<?> junit4TestAdapterClass = loadJUnit4AdapterClass();
    
    if (junit4TestAdapterClass != null) {
        junit4 = true;
        return instantiateJUnit4Adapter(junit4TestAdapterClass, testClass);
    } else {
        junit4 = false;
        return createJUnit3Suite(testClass); // fallback
    }
}

private Class<?> loadJUnit4AdapterClass() {
    try {
        Class.forName("java.lang.annotation.Annotation"); // Check for JDK 5+
        
        if (loader == null) {
            if (methods != null) {
                return Class.forName("org.apache.tools.ant.taskdefs.optional.junit.JUnit4TestMethodAdapter");
            }
            return Class.forName(JUNIT_4_TEST_ADAPTER);
        } else {
            if (methods != null) {
                return Class.forName("org.apache.tools.ant.taskdefs.optional.junit.JUnit4TestMethodAdapter", true, loader);
            }
            return Class.forName(JUNIT_4_TEST_ADAPTER, true, loader);
        }
    } catch (ClassNotFoundException e) {
        return null;
    }
}

private Test instantiateJUnit4Adapter(Class<?> adapterClass, Class<?> testClass) throws Exception {
    Class<?>[] formalParams;
    Object[] actualParams;
    
    if (methods != null) {
        formalParams = new Class[]{Class.class, String[].class};
        actualParams = new Object[]{testClass, methods};
    } else {
        formalParams = new Class[]{Class.class};
        actualParams = new Object[]{testClass};
    }
    
    return (Test) adapterClass.getConstructor(formalParams).newInstance(actualParams);
}

private void executeSuite(TestSuiteExecutionResult result) {
    long start = System.currentTimeMillis();
    fireStartTestSuite();
    result.startTestSuiteSuccess = true;
    
    if (result.exception != null) {
        handleSuiteConstructionException(result.exception);
    } else {
        runTestSuite(result.suite, start);
    }
}

private void handleSuiteConstructionException(Throwable exception) {
    final int formatterSize = formatters.size();
    for (int i = 0; i < formatterSize; i++) {
        ((TestListener) formatters.elementAt(i)).addError(null, exception);
    }
    junitTest.setCounts(1, 0, 1);
    junitTest.setRunTime(0);
}

private void runTestSuite(Test suite, long startTime) {
    try {
        logTestListenerEvent("tests to run: " + suite.countTestCases());
        suite.run(res);
    } finally {
        updateTestCounts(startTime);
    }
}

private void updateTestCounts(long startTime) {
    if (junit4 || isJUnit4AdapterSuite()) {
        int[] cnts = findJUnit4FailureErrorCount(res);
        junitTest.setCounts(res.runCount(), cnts[0], cnts[1]);
    } else {
        junitTest.setCounts(res.runCount(), res.failureCount(), res.errorCount());
    }
    junitTest.setRunTime(System.currentTimeMillis() - startTime);
}

private boolean isJUnit4AdapterSuite() {
    return suite != null && suite.getClass().getName().equals(JUNIT_4_TEST_ADAPTER);
}

private void cleanupAndReport(TestSuiteExecutionResult executionResult, 
                             ByteArrayOutputStream outStrm, 
                             ByteArrayOutputStream errStrm) {
    try {
        restoreSystemState();
        closeStreams();
        
        if (executionResult.startTestSuiteSuccess) {
            sendOutAndErr(new String(outStrm.toByteArray()),
                         new String(errStrm.toByteArray()));
        }
    } finally {
        fireEndTestSuite();
        updateReturnCode();
    }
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

// Helper class to encapsulate execution results
private static class TestSuiteExecutionResult {
    Test suite;
    Throwable exception;
    int retCode = SUCCESS;
    boolean startTestSuiteSuccess = false;
}