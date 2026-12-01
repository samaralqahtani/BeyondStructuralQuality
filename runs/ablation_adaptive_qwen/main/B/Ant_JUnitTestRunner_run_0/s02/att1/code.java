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
            handleSuiteConstructionError(suiteInfo.exception);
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
    TestSuiteInfo suiteInfo = new TestSuiteInfo();
    
    try {
        Class testClass = loadTestClass();
        final boolean testMethodsSpecified = (methods != null);
        
        if (!testMethodsSpecified && hasSuiteMethod(testClass)) {
            suiteInfo.suite = invokeSuiteMethod(testClass);
        } else {
            suiteInfo = createAdaptedTestSuite(testClass, testMethodsSpecified);
        }
    } catch (Throwable e) {
        retCode = ERRORS;
        suiteInfo.exception = e;
    }
    
    return suiteInfo;
}

private Class loadTestClass() throws ClassNotFoundException {
    if (loader == null) {
        return Class.forName(junitTest.getName());
    } else {
        return Class.forName(junitTest.getName(), true, loader);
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

private TestSuiteInfo createAdaptedTestSuite(Class testClass, boolean testMethodsSpecified) {
    TestSuiteInfo suiteInfo = new TestSuiteInfo();
    
    if (junit.framework.TestCase.class.isAssignableFrom(testClass)) {
        suiteInfo.suite = createJUnit3TestSuite(testClass, testMethodsSpecified);
    } else {
        suiteInfo = createJUnit4TestSuite(testClass, testMethodsSpecified);
    }
    
    return suiteInfo;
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

private TestSuiteInfo createJUnit4TestSuite(Class testClass, boolean testMethodsSpecified) {
    TestSuiteInfo suiteInfo = new TestSuiteInfo();
    
    try {
        Class.forName("java.lang.annotation.Annotation");
        Class junit4TestAdapterClass = loadJUnit4AdapterClass(testMethodsSpecified);
        suiteInfo.junittest4 = junit4TestAdapterClass != null;
        
        if (suiteInfo.junittest4) {
            suiteInfo.suite = instantiateJUnit4Adapter(junit4TestAdapterClass, testClass, testMethodsSpecified);
        } else {
            suiteInfo.suite = createJUnit3TestSuite(testClass, testMethodsSpecified);
        }
    } catch (ClassNotFoundException e) {
        suiteInfo.suite = createJUnit3TestSuite(testClass, testMethodsSpecified);
    } catch (Exception e) {
        suiteInfo.exception = e;
    }
    
    return suiteInfo;
}

private Class loadJUnit4AdapterClass(boolean testMethodsSpecified) throws ClassNotFoundException {
    if (loader == null) {
        Class adapterClass = Class.forName(JUNIT_4_TEST_ADAPTER);
        if (testMethodsSpecified) {
            adapterClass = Class.forName("org.apache.tools.ant.taskdefs.optional.junit.JUnit4TestMethodAdapter");
        }
        return adapterClass;
    } else {
        Class adapterClass = Class.forName(JUNIT_4_TEST_ADAPTER, true, loader);
        if (testMethodsSpecified) {
            adapterClass = Class.forName("org.apache.tools.ant.taskdefs.optional.junit.JUnit4TestMethodAdapter", true, loader);
        }
        return adapterClass;
    }
}

private Test instantiateJUnit4Adapter(Class adapterClass, Class testClass, boolean testMethodsSpecified) 
        throws Exception {
    Class[] formalParams;
    Object[] actualParams;
    
    if (testMethodsSpecified) {
        formalParams = new Class[] {Class.class, String[].class};
        actualParams = new Object[] {testClass, methods};
    } else {
        formalParams = new Class[] {Class.class};
        actualParams = new Object[] {testClass};
    }
    
    return (Test) adapterClass.getConstructor(formalParams).newInstance(actualParams);
}

private void handleSuiteConstructionError(Throwable exception) {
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
    if (suiteInfo.junittest4 || 
        (suiteInfo.suite != null && 
         suiteInfo.suite.getClass().getName().equals(JUNIT_4_TEST_ADAPTER))) {
        int[] cnts = findJUnit4FailureErrorCount(res);
        junitTest.setCounts(res.runCount(), cnts[0], cnts[1]);
    } else {
        junitTest.setCounts(res.runCount(), res.failureCount(), res.errorCount());
    }
    junitTest.setRunTime(System.currentTimeMillis() - start);
}

private void cleanupAfterExecution(ByteArrayOutputStream errStrm, ByteArrayOutputStream outStrm, 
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

    systemError.close();
    systemError = null;
    systemOut.close();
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

private static class TestSuiteInfo {
    Test suite;
    Throwable exception;
    boolean junittest4 = false;
}