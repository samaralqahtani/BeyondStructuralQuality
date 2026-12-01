public void run() {
    res = new TestResult();
    res.addListener(wrapListener(this));
    addFormatterListeners();

    ByteArrayOutputStream errStrm = new ByteArrayOutputStream();
    ByteArrayOutputStream outStrm = new ByteArrayOutputStream();

    setupIOStreams(outStrm, errStrm);

    TestSuiteExecutionResult executionResult = createTestSuite();
    
    long start = System.currentTimeMillis();
    boolean startTestSuiteSuccess = false;

    try {
        fireStartTestSuite();
        startTestSuiteSuccess = true;
        
        if (executionResult.hasException()) {
            handleSuiteCreationException(executionResult.getException());
        } else {
            executeTestSuite(executionResult.getSuite());
        }
    } finally {
        cleanupResources(startTestSuiteSuccess, outStrm, errStrm, start);
    }
    
    fireEndTestSuite();
    determineReturnCode();
}

private void addFormatterListeners() {
    final int size = formatters.size();
    for (int i = 0; i < size; i++) {
        res.addListener(wrapListener((TestListener) formatters.elementAt(i)));
    }
}

private TestSuiteExecutionResult createTestSuite() {
    try {
        Class<?> testClass = loadTestClass();
        Method suiteMethod = findSuiteMethod(testClass);
        
        if (suiteMethod != null) {
            Test suite = (Test) suiteMethod.invoke(null);
            return new TestSuiteExecutionResult(suite);
        } else {
            return createAdaptedTestSuite(testClass);
        }
    } catch (Throwable e) {
        retCode = ERRORS;
        return new TestSuiteExecutionResult(e);
    }
}

private Class<?> loadTestClass() throws ClassNotFoundException {
    if (loader == null) {
        return Class.forName(junitTest.getName());
    } else {
        return Class.forName(junitTest.getName(), true, loader);
    }
}

private Method findSuiteMethod(Class<?> testClass) throws NoSuchMethodException {
    if (methods != null) {
        return null;
    }
    
    try {
        return testClass.getMethod("suite");
    } catch (NoSuchMethodException e) {
        return null;
    }
}

private TestSuiteExecutionResult createAdaptedTestSuite(Class<?> testClass) {
    boolean useJUnit4 = shouldUseJUnit4(testClass);
    junit4 = useJUnit4;

    if (useJUnit4) {
        return createJUnit4TestSuite(testClass);
    } else {
        return createJUnit3TestSuite(testClass);
    }
}

private boolean shouldUseJUnit4(Class<?> testClass) {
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

private TestSuiteExecutionResult createJUnit4TestSuite(Class<?> testClass) {
    try {
        Class<?> junit4TestAdapterClass = loadJUnit4AdapterClass();
        boolean useSingleMethodAdapter = (methods != null);
        
        Class<?>[] formalParams;
        Object[] actualParams;
        
        if (useSingleMethodAdapter) {
            formalParams = new Class[]{Class.class, String[].class};
            actualParams = new Object[]{testClass, methods};
        } else {
            formalParams = new Class[]{Class.class};
            actualParams = new Object[]{testClass};
        }
        
        Test suite = (Test) junit4TestAdapterClass
            .getConstructor(formalParams)
            .newInstance(actualParams);
            
        return new TestSuiteExecutionResult(suite);
    } catch (Exception e) {
        retCode = ERRORS;
        return new TestSuiteExecutionResult(e);
    }
}

private Class<?> loadJUnit4AdapterClass() throws ClassNotFoundException {
    boolean testMethodsSpecified = (methods != null);
    
    if (loader == null) {
        if (testMethodsSpecified) {
            return Class.forName("org.apache.tools.ant.taskdefs.optional.junit.JUnit4TestMethodAdapter");
        } else {
            return Class.forName(JUNIT_4_TEST_ADAPTER);
        }
    } else {
        if (testMethodsSpecified) {
            return Class.forName("org.apache.tools.ant.taskdefs.optional.junit.JUnit4TestMethodAdapter", true, loader);
        } else {
            return Class.forName(JUNIT_4_TEST_ADAPTER, true, loader);
        }
    }
}

private TestSuiteExecutionResult createJUnit3TestSuite(Class<?> testClass) {
    try {
        Test suite;
        if (methods == null) {
            suite = new TestSuite(testClass);
        } else if (methods.length == 1) {
            suite = TestSuite.createTest(testClass, methods[0]);
        } else {
            TestSuite testSuite = new TestSuite(testClass.getName());
            for (String method : methods) {
                testSuite.addTest(TestSuite.createTest(testClass, method));
            }
            suite = testSuite;
        }
        return new TestSuiteExecutionResult(suite);
    } catch (Exception e) {
        retCode = ERRORS;
        return new TestSuiteExecutionResult(e);
    }
}

private void handleSuiteCreationException(Throwable exception) {
    final int formatterSize = formatters.size();
    for (int i = 0; i < formatterSize; i++) {
        ((TestListener) formatters.elementAt(i)).addError(null, exception);
    }
    junitTest.setCounts(1, 0, 1);
    junitTest.setRunTime(0);
}

private void executeTestSuite(Test suite) {
    try {
        logTestListenerEvent("tests to run: " + suite.countTestCases());
        suite.run(res);
    } finally {
        updateTestCounts(suite);
    }
}

private void updateTestCounts(Test suite) {
    if (junit4 || suite.getClass().getName().equals(JUNIT_4_TEST_ADAPTER)) {
        int[] cnts = findJUnit4FailureErrorCount(res);
        junitTest.setCounts(res.runCount(), cnts[0], cnts[1]);
    } else {
        junitTest.setCounts(res.runCount(), res.failureCount(), res.errorCount());
    }
}

private void cleanupResources(boolean startTestSuiteSuccess, 
                              ByteArrayOutputStream outStrm, 
                              ByteArrayOutputStream errStrm, 
                              long startTime) {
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
    
    if (startTestSuiteSuccess) {
        sendOutAndErr(new String(outStrm.toByteArray()),
                      new String(errStrm.toByteArray()));
    }
    
    systemError = null;
    systemOut = null;
}

private void closeStreams() {
    try {
        systemError.close();
    } catch (Exception e) {
        // Ignore
    }
    try {
        systemOut.close();
    } catch (Exception e) {
        // Ignore
    }
}

private void determineReturnCode() {
    if (retCode != SUCCESS || junitTest.errorCount() != 0) {
        retCode = ERRORS;
    } else if (junitTest.failureCount() != 0) {
        retCode = FAILURES;
    }
}

private static class TestSuiteExecutionResult {
    private final Test suite;
    private final Throwable exception;
    
    public TestSuiteExecutionResult(Test suite) {
        this.suite = suite;
        this.exception = null;
    }
    
    public TestSuiteExecutionResult(Throwable exception) {
        this.suite = null;
        this.exception = exception;
    }
    
    public boolean hasException() {
        return exception != null;
    }
    
    public Throwable getException() {
        return exception;
    }
    
    public Test getSuite() {
        return suite;
    }
}