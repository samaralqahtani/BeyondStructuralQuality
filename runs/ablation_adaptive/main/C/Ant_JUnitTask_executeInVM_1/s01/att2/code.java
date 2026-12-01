private TestResultHolder executeInVM(JUnitTest arg) throws BuildException {
    setupJUnitDelegateIfNeeded();
    JUnitTest test = cloneAndSetProperties(arg);
    logIgnoredAttributes();
    setSystemProperties();

    try {
        logSystemProperties();
        setupClassLoader();
        setupTestRunner(test);
        addSummaryFormatterIfRequired();
        runner.setPermissions(perm);
        addFormattersToRunner(test);
        runner.run();

        return createTestResult();
    } finally {
        restoreSystemProperties();
        resetClassLoaderContext();
    }
}

private void addFormattersToRunner(JUnitTest test) {
    final FormatterElement[] feArray = mergeFormatters(test);
    for (int i = 0; i < feArray.length; i++) {
        FormatterElement fe = feArray[i];
        if (fe.shouldUse(this)) {
            File outFile = getOutput(fe, test);
            if (outFile != null) {
                fe.setOutfile(outFile);
            } else {
                fe.setOutput(getDefaultOutput());
            }
            runner.addFormatter(fe.createFormatter(classLoader));
        }
    }
}

// The rest of the helper methods remain the same as in the previous attempt