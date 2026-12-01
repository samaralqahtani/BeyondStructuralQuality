private Test getTestSuiteFromTestClass(Class testClass, boolean testMethodsSpecified) throws Exception {
    Class junit4TestAdapterClass = null;
    boolean useSingleMethodAdapter = false;

    if (junit.framework.TestCase.class.isAssignableFrom(testClass)) {
        // Do not use JUnit 4 API for running JUnit 3.x tests
    } else {
        try {
            Class.forName("java.lang.annotation.Annotation");
            junit4TestAdapterClass = getJUnit4TestAdapterClass(testMethodsSpecified);
        } catch (ClassNotFoundException e) {
            // OK, fall back to JUnit 3.
        }
    }

    junit4 = junit4TestAdapterClass != null;

    if (junit4) {
        return getJUnit4TestSuite(testClass, junit4TestAdapterClass, useSingleMethodAdapter);
    } else {
        return getJUnit3TestSuite(testClass, testMethodsSpecified);
    }
}

private Class getJUnit4TestAdapterClass(boolean testMethodsSpecified) throws ClassNotFoundException {
    Class junit4TestAdapterClass;
    if (loader == null) {
        junit4TestAdapterClass = Class.forName(JUNIT_4_TEST_ADAPTER);
        if (testMethodsSpecified) {
            junit4TestAdapterClass = Class.forName("org.apache.tools.ant.taskdefs.optional.junit.JUnit4TestMethodAdapter");
        }
    } else {
        junit4TestAdapterClass = Class.forName(JUNIT_4_TEST_ADAPTER, true, loader);
        if (testMethodsSpecified) {
            junit4TestAdapterClass = Class.forName("org.apache.tools.ant.taskdefs.optional.junit.JUnit4TestMethodAdapter", true, loader);
        }
    }
    return junit4TestAdapterClass;
}

private Test getJUnit4TestSuite(Class testClass, Class junit4TestAdapterClass, boolean useSingleMethodAdapter) throws Exception {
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
}

private Test getJUnit3TestSuite(Class testClass, boolean testMethodsSpecified) {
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