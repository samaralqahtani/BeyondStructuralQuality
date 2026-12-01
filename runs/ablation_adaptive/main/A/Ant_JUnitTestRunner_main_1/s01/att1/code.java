public static void main(String[] args) throws IOException {
    if (args.length == 0) {
        System.err.println("required argument TestClassName missing");
        System.exit(ERRORS);
    }

    boolean multipleTests = processFirstArgument(args);
    Properties props = new Properties();
    String[] methods = processArguments(args, props);

    Hashtable p = System.getProperties();
    for (Enumeration e = p.keys(); e.hasMoreElements();) {
        Object key = e.nextElement();
        props.put(key, p.get(key));
    }

    int returnCode = processTests(args, multipleTests, methods, props);
    registerNonCrash();
    System.exit(returnCode);
}

private static boolean processFirstArgument(String[] args) {
    if (args[0].startsWith(Constants.TESTSFILE)) {
        args[0] = args[0].substring(Constants.TESTSFILE.length());
        return true;
    }
    return false;
}

private static String[] processArguments(String[] args, Properties props) {
    String[] methods = null;
    for (int i = 1; i < args.length; i++) {
        if (args[i].startsWith(Constants.METHOD_NAMES)) {
            methods = processMethodNames(args, i);
        } else if (args[i].startsWith(Constants.PROPSFILE)) {
            processPropsFile(args, i, props);
        } else {
            processOtherArguments(args, i);
        }
    }
    return methods;
}

private static String[] processMethodNames(String[] args, int i) {
    try {
        String methodsList = args[i].substring(Constants.METHOD_NAMES.length());
        return JUnitTest.parseTestMethodNamesList(methodsList);
    } catch (IllegalArgumentException ex) {
        System.err.println("Invalid specification of test method names: " + args[i]);
        System.exit(ERRORS);
    }
    return null;
}

private static void processPropsFile(String[] args, int i, Properties props) {
    try (FileInputStream in = new FileInputStream(args[i].substring(Constants.PROPSFILE.length()))) {
        props.load(in);
    } catch (IOException e) {
        e.printStackTrace();
    }
}

private static void processOtherArguments(String[] args, int i) {
    // similar to the original code, but extracted into a separate method
}

private static int processTests(String[] args, boolean multipleTests, String[] methods, Properties props) {
    int returnCode = SUCCESS;
    if (multipleTests) {
        returnCode = processMultipleTests(args, props);
    } else {
        returnCode = processSingleTest(args, methods, props);
    }
    return returnCode;
}

private static int processMultipleTests(String[] args, Properties props) {
    // similar to the original code, but extracted into a separate method
}

private static int processSingleTest(String[] args, String[] methods, Properties props) {
    // similar to the original code, but extracted into a separate method
}