public void run() {
    res = new TestResult();
    res.addListener(wrapListener(this));
    
    final int size = formatters.size();
    for (int i = 0; i < size; i++) {
        res.addListener(wrapListener((TestListener) formatters.elementAt(i)));
    }

    ByteArrayOutputStream errStrm = new ByteArrayOutputStream();
    ByteArrayOutputStream outStrm = new ByteArrayOutputStream();

    setupIOStreams(outStrm, errStrm);

    Test suite = null;
    Throwable exception = null;
    boolean startTestSuiteSuccess = false;

    try {
        try {
            suite = createTestSuite();
        } catch (Throwable e) {
            retCode = ERRORS;
            exception = e;
        }

        long start = System.currentTimeMillis();
        fireStartTestSuite();
        startTestSuiteSuccess = true;
        
        processTestExecution(exception, suite, start);
        
    } finally {
        cleanupResources(errStrm, outStrm, startTestSuiteSuccess);
    }
    
    fireEndTestSuite();
    updateReturnCode();
}

private Test createTestSuite() throws Exception {
    Class<?> testClass = loadTestClass();
    final boolean testMethodsSpecified = (methods != null);
    
    // Try to get suite method first
    Method suiteMethod = getSuiteMethod(testClass, testMethodsSpecified);
    if (suiteMethod != null) {
        return (Test) suiteMethod.invoke(null);
    }
    
    // Determine if we should use JUnit 4
    boolean useSingleMethodAdapter = false;
    Class<?> junit4TestAdapterClass = null;
    
    if (!junit.framework.TestCase.class.isAssignableFrom(testClass)) {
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

private Class<?> loadTestClass() throws ClassNotFoundException {
    if (loader == null) {
        return Class.forName(junitTest.getName());
    } else {
        return Class.forName(junitTest.getName(), true, loader);
    }
}

private Method getSuiteMethod(Class<?> testClass, boolean testMethodsSpecified) {
    if (testMethodsSpecified) {
        return null;
    }
    
    try {
        return testClass.getMethod("suite");
    } catch (NoSuchMethodException e) {
        return null;
    }
}

private Class<?> getJUnit4AdapterClass(boolean testMethodsSpecified) {
    try {
        Class.forName("java.lang.annotation.Annotation");
        Class<?> adapterClass;
        
        if (loader == null) {
            adapterClass = Class.forName(JUNIT_4_TEST_ADAPTER);
            if (testMethodsSpecified) {
                adapterClass = Class.forName(
                    "org.apache.tools.ant.taskdefs.optional.junit.JUnit4TestMethodAdapter");
            }
        } else {
            adapterClass = Class.forName(JUNIT_4_TEST_ADAPTER, true, loader);
            if (testMethodsSpecified) {
                adapterClass = Class.forName(
                    "org.apache.tools.ant.taskdefs.optional.junit.JUnit4TestMethodAdapter",
                    true, loader);
            }
        }
        return adapterClass;
    } catch (ClassNotFoundException e) {
        return null;
    }
}

private Test createJUnit4TestSuite(Class<?> testClass, Class<?> adapterClass, 
                                  boolean useSingleMethodAdapter) throws Exception {
    Class<?>[] formalParams;
    Object[] actualParams;
    
    if (useSingleMethodAdapter) {
        formalParams = new Class[]{Class.class, String[].class};
        actualParams = new Object[]{testClass, methods};
    } else {
        formalParams = new Class[]{Class.class};
        actualParams = new Object[]{testClass};
    }
    
    return (Test) adapterClass.getConstructor(formalParams).newInstance(actualParams);
}

private Test createJUnit3TestSuite(Class<?> testClass, boolean testMethodsSpecified) {
    if (!testMethodsSpecified) {
        return new TestSuite(testClass);
    } else if (methods.length == 1) {
        return TestSuite.createTest(testClass, methods[0]);
    } else {
        TestSuite testSuite = new TestSuite(testClass.getName());
        for (String method : methods) {
            testSuite.addTest(TestSuite.createTest(testClass, method));
        }
        return testSuite;
    }
}

private void processTestExecution(Throwable exception, Test suite, long start) {
    if (exception != null) {
        handleExceptionInSetup(exception);
    } else {
        executeTests(suite, start);
    }
}

private void handleExceptionInSetup(Throwable exception) {
    final int formatterSize = formatters.size();
    for (int i = 0; i < formatterSize; i++) {
        ((TestListener) formatters.elementAt(i)).addError(null, exception);
    }
    junitTest.setCounts(1, 0, 1);
    junitTest.setRunTime(0);
}

private void executeTests(Test suite, long start) {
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