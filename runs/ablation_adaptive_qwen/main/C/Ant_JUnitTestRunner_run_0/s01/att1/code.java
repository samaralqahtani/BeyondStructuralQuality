public void run() {
    res = new TestResult();
    res.addListener(wrapListener(this));
    addFormatterListeners();
    
    ByteArrayOutputStream errStrm = new ByteArrayOutputStream();
    ByteArrayOutputStream outStrm = new ByteArrayOutputStream();
    
    setupIOStreams(outStrm, errStrm);
    
    Test suite = null;
    Throwable exception = null;
    boolean startTestSuiteSuccess = false;
    
    try {
        suite = createTestSuite();
        exception = getExceptionFromSuiteCreation();
        
        long start = System.currentTimeMillis();
        fireStartTestSuite();
        startTestSuiteSuccess = true;
        
        if (exception != null) {
            handleSuiteConstructionException(exception);
        } else {
            executeTestSuite(suite, start);
        }
    } finally {
        cleanupAfterExecution(errStrm, outStrm, startTestSuiteSuccess);
    }
    
    fireEndTestSuite();
    setReturnCodeBasedOnResults();
}

private void addFormatterListeners() {
    final int size = formatters.size();
    for (int i = 0; i < size; i++) {
        res.addListener(wrapListener((TestListener) formatters.elementAt(i)));
    }
}

private Test createTestSuite() {
    try {
        Class testClass = loadTestClass();
        return createSuiteInstance(testClass);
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

private Test createSuiteInstance(Class testClass) throws Exception {
    final boolean testMethodsSpecified = (methods != null);
    
    if (!testMethodsSpecified) {
        Method suiteMethod = getSuiteMethod(testClass);
        if (suiteMethod != null) {
            return (Test) suiteMethod.invoke(null, new Class[0]);
        }
    }
    
    return createAdaptedTestSuite(testClass, testMethodsSpecified);
}

private Method getSuiteMethod(Class testClass) {
    try {
        return testClass.getMethod("suite", new Class[0]);
    } catch (NoSuchMethodException e) {
        return null;
    }
}

private Test createAdaptedTestSuite(Class testClass, boolean testMethodsSpecified) throws Exception {
    Class junit4TestAdapterClass = null;
    boolean useSingleMethodAdapter = shouldUseSingleMethodAdapter(testClass, testMethodsSpecified);
    
    if (useSingleMethodAdapter) {
        junit4TestAdapterClass = loadJUnit4TestMethodAdapter();
    } else if (shouldUseJUnit4Adapter(testClass)) {
        junit4TestAdapterClass = loadJUnit4TestAdapter();
    }
    
    junit4 = junit4TestAdapterClass != null;
    
    if (junit4) {
        return instantiateJUnit4Adapter(junit4TestAdapterClass, testClass, testMethodsSpecified);
    } else {
        return createJUnit3TestSuite(testClass, testMethodsSpecified);
    }
}

private boolean shouldUseSingleMethodAdapter(Class testClass, boolean testMethodsSpecified) {
    return testMethodsSpecified && 
           !junit.framework.TestCase.class.isAssignableFrom(testClass);
}

private Class loadJUnit4TestMethodAdapter() throws ClassNotFoundException {
    if (loader == null) {
        return Class.forName("org.apache.tools.ant.taskdefs.optional.junit.JUnit4TestMethodAdapter");
    } else {
        return Class.forName("org.apache.tools.ant.taskdefs.optional.junit.JUnit4TestMethodAdapter", true, loader);
    }
}

private Class loadJUnit4TestAdapter() throws ClassNotFoundException {
    if (loader == null) {
        return Class.forName(JUNIT_4_TEST_ADAPTER);
    } else {
        return Class.forName(JUNIT_4_TEST_ADAPTER, true, loader);
    }
}

private boolean shouldUseJUnit4Adapter(Class testClass) {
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

private Throwable getExceptionFromSuiteCreation() {
    return null; // Exception handling is done in catch block
}

private void handleSuiteConstructionException(Throwable exception) {
    final int formatterSize = formatters.size();
    for (int i = 0; i < formatterSize; i++) {
        ((TestListener) formatters.elementAt(i)).addError(null, exception);
    }
    junitTest.setCounts(1, 0, 1);
    junitTest.setRunTime(0);
}

private void executeTestSuite(Test suite, long startTime) {
    logTestListenerEvent("tests to run: " + suite.countTestCases());
    suite.run(res);
    
    if (junit4 || suite.getClass().getName().equals(JUNIT_4_TEST_ADAPTER)) {
        int[] cnts = findJUnit4FailureErrorCount(res);
        junitTest.setCounts(res.runCount(), cnts[0], cnts[1]);
    } else {
        junitTest.setCounts(res.runCount(), res.failureCount(), res.errorCount());
    }
    junitTest.setRunTime(System.currentTimeMillis() - startTime);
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
        sendOutAndErr(new String(outStrm.toByteArray()), new String(errStrm.toByteArray()));
    }
}

private void setReturnCodeBasedOnResults() {
    if (retCode != SUCCESS || junitTest.errorCount() != 0) {
        retCode = ERRORS;
    } else if (junitTest.failureCount() != 0) {
        retCode = FAILURES;
    }
}