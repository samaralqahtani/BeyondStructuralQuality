public void run() {
    res = new TestResult();
    res.addListener(wrapListener(this));
    addFormattersToListeners();
    
    ByteArrayOutputStream errStrm = new ByteArrayOutputStream();
    ByteArrayOutputStream outStrm = new ByteArrayOutputStream();
    setupIOStreams(outStrm, errStrm);
    
    TestSuiteInfo suiteInfo = createTestSuite();
    long start = System.currentTimeMillis();
    
    boolean startTestSuiteSuccess = false;
    try {
        fireStartTestSuite();
        startTestSuiteSuccess = true;
        
        if (suiteInfo.exception != null) {
            handleSuiteCreationException(suiteInfo.exception);
        } else {
            executeTestSuite(suiteInfo.suite);
        }
        
        updateTestCounts(suiteInfo, start);
    } finally {
        cleanupAfterExecution(errStrm, outStrm, startTestSuiteSuccess);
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

private TestSuiteInfo createTestSuite() {
    TestSuiteInfo info = new TestSuiteInfo();
    try {
        Class testClass = loadTestClass();
        info.suite = buildTestSuite(testClass);
    } catch (Throwable e) {
        retCode = ERRORS;
        info.exception = e;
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

private Test buildTestSuite(Class testClass) throws Exception {
    final boolean testMethodsSpecified = (methods != null);
    
    if (!testMethodsSpecified && hasSuiteMethod(testClass)) {
        return invokeSuiteMethod(testClass);
    } else {
        return createAdaptedTestSuite(testClass, testMethodsSpecified);
    }
}

private boolean hasSuiteMethod(Class testClass) {
    try {
        testClass.getMethod("suite", new Class[0]);
        return true;
    } catch (NoSuchMethodException e) {
        return false;
    }
}

private Test invokeSuiteMethod(Class testClass) throws Exception {
    Method suiteMethod = testClass.getMethod("suite", new Class[0]);
    return (Test) suiteMethod.invoke(null, new Class[0]);
}

private Test createAdaptedTestSuite(Class testClass, boolean testMethodsSpecified) throws Exception {
    Class junit4TestAdapterClass = null;
    boolean useSingleMethodAdapter = false;
    
    if (!junit.framework.TestCase.class.isAssignableFrom(testClass)) {
        junit4TestAdapterClass = loadJunit4Adapter(testMethodsSpecified);
        useSingleMethodAdapter = junit4TestAdapterClass != null && testMethodsSpecified;
    }
    
    junit4 = junit4TestAdapterClass != null;
    
    if (junit4) {
        return instantiateJunit4Adapter(junit4TestAdapterClass, testClass, useSingleMethodAdapter);
    } else {
        return createJunit3TestSuite(testClass, testMethodsSpecified);
    }
}

private Class loadJunit4Adapter(boolean testMethodsSpecified) {
    try {
        Class.forName("java.lang.annotation.Annotation");
        if (loader == null) {
            String className = testMethodsSpecified ? 
                "org.apache.tools.ant.taskdefs.optional.junit.JUnit4TestMethodAdapter" : 
                JUNIT_4_TEST_ADAPTER;
            return Class.forName(className);
        } else {
            String className = testMethodsSpecified ? 
                "org.apache.tools.ant.taskdefs.optional.junit.JUnit4TestMethodAdapter" : 
                JUNIT_4_TEST_ADAPTER;
            return Class.forName(className, true, loader);
        }
    } catch (ClassNotFoundException e) {
        return null;
    }
}

private Test instantiateJunit4Adapter(Class adapterClass, Class testClass, boolean useSingleMethod) 
        throws Exception {
    Class[] formalParams;
    Object[] actualParams;
    
    if (useSingleMethod) {
        formalParams = new Class[] {Class.class, String[].class};
        actualParams = new Object[] {testClass, methods};
    } else {
        formalParams = new Class[] {Class.class};
        actualParams = new Object[] {testClass};
    }
    
    return (Test) adapterClass.getConstructor(formalParams).newInstance(actualParams);
}

private Test createJunit3TestSuite(Class testClass, boolean testMethodsSpecified) {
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

private void handleSuiteCreationException(Throwable exception) {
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

private void updateTestCounts(TestSuiteInfo suiteInfo, long start) {
    if (junit4 || (suiteInfo.suite != null && 
        suiteInfo.suite.getClass().getName().equals(JUNIT_4_TEST_ADAPTER))) {
        int[] cnts = findJUnit4FailureErrorCount(res);
        junitTest.setCounts(res.runCount(), cnts[0], cnts[1]);
    } else {
        junitTest.setCounts(res.runCount(), res.failureCount(), res.errorCount());
    }
    junitTest.setRunTime(System.currentTimeMillis() - start);
}

private void cleanupAfterExecution(ByteArrayOutputStream errStrm, 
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

private void updateReturnCode() {
    if (retCode != SUCCESS || junitTest.errorCount() != 0) {
        retCode = ERRORS;
    } else if (junitTest.failureCount() != 0) {
        retCode = FAILURES;
    }
}

private static class TestSuiteInfo {
    Test suite;
    Throwable exception;
}