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
        suite = createTestSuite(exception);
        
        long start = System.currentTimeMillis();
        fireStartTestSuite();
        startTestSuiteSuccess = true;
        
        if (exception != null) {
            handleSuiteConstructionException(exception);
        } else {
            executeTestSuite(suite, start);
        }
    } finally {
        cleanupAfterTestRun(errStrm, outStrm, startTestSuiteSuccess);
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

private Test createTestSuite(Throwable exception) {
    Test suite = null;
    try {
        Class testClass = loadTestClass();
        suite = buildTestSuite(testClass);
    } catch (Throwable e) {
        retCode = ERRORS;
        exception = e;
    }
    return suite;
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
    
    if (!testMethodsSpecified) {
        // Check for static suite method first
        try {
            Method suiteMethod = testClass.getMethod("suite", new Class[0]);
            return (Test) suiteMethod.invoke(null, new Class[0]);
        } catch (NoSuchMethodException e) {
            // No suite method found, continue with automatic suite creation
        }
    }

    return createAutomatedTestSuite(testClass, testMethodsSpecified);
}

private Test createAutomatedTestSuite(Class testClass, boolean testMethodsSpecified) throws Exception {
    // Handle JUnit 3.x vs JUnit 4 logic
    if (junit.framework.TestCase.class.isAssignableFrom(testClass)) {
        return createJUnit3TestSuite(testClass, testMethodsSpecified);
    } else {
        return createJUnit4TestSuite(testClass, testMethodsSpecified);
    }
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

private Test createJUnit4TestSuite(Class testClass, boolean testMethodsSpecified) throws Exception {
    Class junit4TestAdapterClass = null;
    boolean useSingleMethodAdapter = false;

    try {
        // Check for JDK 5+ features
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
        // Fall back to JUnit 3 behavior
        return createJUnit3TestSuite(testClass, testMethodsSpecified);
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
        return createJUnit3TestSuite(testClass, testMethodsSpecified);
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

private void executeTestSuite(Test suite, long startTime) {
    logTestListenerEvent("tests to run: " + suite.countTestCases());
    suite.run(res);
    
    long elapsedTime = System.currentTimeMillis() - startTime;
    
    if (junit4 || suite.getClass().getName().equals(JUNIT_4_TEST_ADAPTER)) {
        int[] cnts = findJUnit4FailureErrorCount(res);
        junitTest.setCounts(res.runCount(), cnts[0], cnts[1]);
    } else {
        junitTest.setCounts(res.runCount(), res.failureCount(), res.errorCount());
    }
    junitTest.setRunTime(elapsedTime);
}

private void cleanupAfterTestRun(ByteArrayOutputStream errStrm, ByteArrayOutputStream outStrm, 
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
    // junitTest has the correct counts for JUnit4, while res doesn't
    if (retCode != SUCCESS || junitTest.errorCount() != 0) {
        retCode = ERRORS;
    } else if (junitTest.failureCount() != 0) {
        retCode = FAILURES;
    }
}