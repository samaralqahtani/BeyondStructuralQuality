public void run() {
    res = new TestResult();
    res.addListener(wrapListener(this));
    addFormattersToListeners();
    
    ByteArrayOutputStream errStrm = new ByteArrayOutputStream();
    ByteArrayOutputStream outStrm = new ByteArrayOutputStream();
    setupIOStreams(outStrm, errStrm);
    
    TestSuiteInfo testSuiteInfo = createTestSuite();
    long start = System.currentTimeMillis();
    
    boolean startTestSuiteSuccess = false;
    try {
        fireStartTestSuite();
        startTestSuiteSuccess = true;
        
        if (testSuiteInfo.hasException()) {
            handleSuiteConstructionException(testSuiteInfo.getException());
        } else {
            executeTestSuite(testSuiteInfo.getSuite());
        }
        
        updateTestCounts(testSuiteInfo, start);
    } finally {
        cleanupResources(errStrm, outStrm, startTestSuiteSuccess);
    }
    
    fireEndTestSuite();
    determineReturnCode();
}

private void addFormattersToListeners() {
    final int size = formatters.size();
    for (int i = 0; i < size; i++) {
        res.addListener(wrapListener((TestListener) formatters.elementAt(i)));
    }
}

private TestSuiteInfo createTestSuite() {
    TestSuiteInfo info = new TestSuiteInfo();
    try {
        Class testClass = loadTestClass();
        if (!hasTestMethods()) {
            Method suiteMethod = getSuiteMethod(testClass);
            if (suiteMethod != null) {
                info.setSuite((Test) suiteMethod.invoke(null, new Class[0]));
                return info;
            }
        }
        
        info.setSuite(createSuiteInstance(testClass));
    } catch (Throwable e) {
        retCode = ERRORS;
        info.setException(e);
    }
    return info;
}

private Class loadTestClass() throws ClassNotFoundException {
    if (loader == null) {
        return Class.forName(junitTest.getName());
    } else {
        return Class.forName(junitTest.getName(), true, loader);
    }
}

private boolean hasTestMethods() {
    return methods != null;
}

private Method getSuiteMethod(Class testClass) {
    try {
        return testClass.getMethod("suite", new Class[0]);
    } catch (NoSuchMethodException e) {
        return null;
    }
}

private Test createSuiteInstance(Class testClass) throws Exception {
    if (junit.framework.TestCase.class.isAssignableFrom(testClass)) {
        return createJUnit3Suite(testClass);
    } else {
        return createJUnit4Suite(testClass);
    }
}

private Test createJUnit3Suite(Class testClass) {
    if (!hasTestMethods()) {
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

private Test createJUnit4Suite(Class testClass) throws Exception {
    Class junit4TestAdapterClass = loadJUnit4AdapterClass();
    junit4 = junit4TestAdapterClass != null;
    
    if (junit4) {
        return instantiateJUnit4Adapter(junit4TestAdapterClass, testClass);
    } else {
        return createJUnit3Suite(testClass);
    }
}

private Class loadJUnit4AdapterClass() {
    try {
        Class.forName("java.lang.annotation.Annotation");
        if (loader == null) {
            if (!hasTestMethods()) {
                return Class.forName(JUNIT_4_TEST_ADAPTER);
            } else {
                return Class.forName("org.apache.tools.ant.taskdefs.optional.junit.JUnit4TestMethodAdapter");
            }
        } else {
            if (!hasTestMethods()) {
                return Class.forName(JUNIT_4_TEST_ADAPTER, true, loader);
            } else {
                return Class.forName("org.apache.tools.ant.taskdefs.optional.junit.JUnit4TestMethodAdapter", true, loader);
            }
        }
    } catch (ClassNotFoundException e) {
        return null;
    }
}

private Test instantiateJUnit4Adapter(Class adapterClass, Class testClass) throws Exception {
    if (hasTestMethods()) {
        Class[] formalParams = new Class[] {Class.class, String[].class};
        Object[] actualParams = new Object[] {testClass, methods};
        return (Test) adapterClass.getConstructor(formalParams).newInstance(actualParams);
    } else {
        Class[] formalParams = new Class[] {Class.class};
        Object[] actualParams = new Object[] {testClass};
        return (Test) adapterClass.getConstructor(formalParams).newInstance(actualParams);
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

private void executeTestSuite(Test suite) {
    logTestListenerEvent("tests to run: " + suite.countTestCases());
    suite.run(res);
}

private void updateTestCounts(TestSuiteInfo info, long startTime) {
    long runTime = System.currentTimeMillis() - startTime;
    if (info.hasException()) {
        junitTest.setRunTime(0);
    } else {
        junitTest.setRunTime(runTime);
    }
    
    if (junit4 || isJUnit4AdapterSuite(info)) {
        int[] cnts = findJUnit4FailureErrorCount(res);
        junitTest.setCounts(res.runCount(), cnts[0], cnts[1]);
    } else {
        junitTest.setCounts(res.runCount(), res.failureCount(), res.errorCount());
    }
}

private boolean isJUnit4AdapterSuite(TestSuiteInfo info) {
    return info.getSuite() != null && 
           info.getSuite().getClass().getName().equals(JUNIT_4_TEST_ADAPTER);
}

private void cleanupResources(ByteArrayOutputStream errStrm, 
                             ByteArrayOutputStream outStrm, 
                             boolean startTestSuiteSuccess) {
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

private void determineReturnCode() {
    if (retCode != SUCCESS || junitTest.errorCount() != 0) {
        retCode = ERRORS;
    } else if (junitTest.failureCount() != 0) {
        retCode = FAILURES;
    }
}

private static class TestSuiteInfo {
    private Test suite;
    private Throwable exception;
    
    public void setSuite(Test suite) {
        this.suite = suite;
    }
    
    public Test getSuite() {
        return suite;
    }
    
    public void setException(Throwable exception) {
        this.exception = exception;
    }
    
    public Throwable getException() {
        return exception;
    }
    
    public boolean hasException() {
        return exception != null;
    }
}