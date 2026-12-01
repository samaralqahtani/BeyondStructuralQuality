public void run() {
    initializeTestResult();

    ByteArrayOutputStream errStrm = new ByteArrayOutputStream();
    ByteArrayOutputStream outStrm = new ByteArrayOutputStream();
    setupIOStreams(outStrm, errStrm);

    Test suite = null;
    Throwable suiteCreationError = null;
    boolean startTestSuiteSuccess = false;

    try {
        try {
            suite = createTestSuite();
        } catch (Throwable e) {
            retCode = ERRORS;
            suiteCreationError = e;
        }

        long start = System.currentTimeMillis();

        fireStartTestSuite();
        startTestSuiteSuccess = true;

        if (suiteCreationError != null) {
            reportSuiteCreationError(suiteCreationError);
        } else {
            runSuite(suite, start);
        }
    } finally {
        restoreEnvironment();

        systemError.close();
        systemError = null;
        systemOut.close();
        systemOut = null;

        if (startTestSuiteSuccess) {
            sendOutAndErr(new String(outStrm.toByteArray()),
                          new String(errStrm.toByteArray()));
        }
    }

    fireEndTestSuite();
    updateReturnCode();
}

private void initializeTestResult() {
    res = new TestResult();
    res.addListener(wrapListener(this));

    final int size = formatters.size();
    for (int i = 0; i < size; i++) {
        TestListener formatter = (TestListener) formatters.elementAt(i);
        res.addListener(wrapListener(formatter));
    }
}

private Test createTestSuite() throws Throwable {
    Class testClass = loadTestClass();
    boolean testMethodsSpecified = methods != null;
    Method suiteMethod = findSuiteMethod(testClass, testMethodsSpecified);

    if (suiteMethod != null) {
        return (Test) suiteMethod.invoke(null, new Object[0]);
    }

    Class adapterClass = findJUnit4Adapter(testClass, testMethodsSpecified);
    junit4 = adapterClass != null;

    if (junit4) {
        return createJUnit4Suite(adapterClass, testClass,
                                 testMethodsSpecified);
    }

    return createJUnit3Suite(testClass, testMethodsSpecified);
}

private Class loadTestClass() throws ClassNotFoundException {
    if (loader == null) {
        return Class.forName(junitTest.getName());
    }

    return Class.forName(junitTest.getName(), true, loader);
}

private Method findSuiteMethod(Class testClass,
                               boolean testMethodsSpecified) {
    if (testMethodsSpecified) {
        return null;
    }

    try {
        return testClass.getMethod("suite", new Class[0]);
    } catch (NoSuchMethodException e) {
        return null;
    }
}

private Class findJUnit4Adapter(Class testClass,
                                boolean testMethodsSpecified) {
    if (junit.framework.TestCase.class.isAssignableFrom(testClass)) {
        return null;
    }

    try {
        Class.forName("java.lang.annotation.Annotation");

        Class adapterClass = loadClass(JUNIT_4_TEST_ADAPTER);
        if (testMethodsSpecified) {
            adapterClass = loadClass(
                "org.apache.tools.ant.taskdefs.optional.junit."
                + "JUnit4TestMethodAdapter");
        }
        return adapterClass;
    } catch (ClassNotFoundException e) {
        return null;
    }
}

private Class loadClass(String className) throws ClassNotFoundException {
    if (loader == null) {
        return Class.forName(className);
    }

    return Class.forName(className, true, loader);
}

private Test createJUnit4Suite(Class adapterClass,
                               Class testClass,
                               boolean testMethodsSpecified)
        throws Exception {
    Class[] formalParameters;
    Object[] actualParameters;

    if (testMethodsSpecified) {
        formalParameters = new Class[] {Class.class, String[].class};
        actualParameters = new Object[] {testClass, methods};
    } else {
        formalParameters = new Class[] {Class.class};
        actualParameters = new Object[] {testClass};
    }

    return (Test) adapterClass.getConstructor(formalParameters)
                              .newInstance(actualParameters);
}

private Test createJUnit3Suite(Class testClass,
                               boolean testMethodsSpecified) {
    if (!testMethodsSpecified) {
        return new TestSuite(testClass);
    }

    if (methods.length == 1) {
        return TestSuite.createTest(testClass, methods[0]);
    }

    TestSuite suite = new TestSuite(testClass.getName());
    for (int i = 0; i < methods.length; i++) {
        suite.addTest(TestSuite.createTest(testClass, methods[i]));
    }
    return suite;
}

private void reportSuiteCreationError(Throwable exception) {
    final int size = formatters.size();
    for (int i = 0; i < size; i++) {
        TestListener formatter = (TestListener) formatters.elementAt(i);
        formatter.addError(null, exception);
    }

    junitTest.setCounts(1, 0, 1);
    junitTest.setRunTime(0);
}

private void runSuite(Test suite, long start) {
    try {
        logTestListenerEvent("tests to run: " + suite.countTestCases());
        suite.run(res);
    } finally {
        updateTestCounts(suite);
        junitTest.setRunTime(System.currentTimeMillis() - start);
    }
}

private void updateTestCounts(Test suite) {
    if (isJUnit4Suite(suite)) {
        int[] counts = findJUnit4FailureErrorCount(res);
        junitTest.setCounts(res.runCount(), counts[0], counts[1]);
        return;
    }

    junitTest.setCounts(res.runCount(),
                        res.failureCount(),
                        res.errorCount());
}

private boolean isJUnit4Suite(Test suite) {
    return junit4
        || suite.getClass().getName().equals(JUNIT_4_TEST_ADAPTER);
}

private void restoreEnvironment() {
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

private void updateReturnCode() {
    if (retCode != SUCCESS || junitTest.errorCount() != 0) {
        retCode = ERRORS;
    } else if (junitTest.failureCount() != 0) {
        retCode = FAILURES;
    }
}