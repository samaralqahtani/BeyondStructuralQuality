import java.io.FileReader;

class CommandLineArguments {
    // Implement this class to parse command line arguments
}

class TestSpec {
    // Implement this class to parse test specifications
}

public static void main(String[] args) throws IOException {
    if (args.length == 0) {
        System.err.println("required argument TestClassName missing");
        System.exit(ERRORS);
    }

    boolean multipleTests = false;
    if (args[0].startsWith(Constants.TESTSFILE)) {
        multipleTests = true;
        args[0] = args[0].substring(Constants.TESTSFILE.length());
    }

    CommandLineArguments commandLineArguments = new CommandLineArguments(args);
    Properties props = loadProperties(commandLineArguments);

    int returnCode = SUCCESS;
    if (multipleTests) {
        returnCode = handleMultipleTests(commandLineArguments, props);
    } else {
        returnCode = launchSingleTest(commandLineArguments, props);
    }

    registerNonCrash();
    System.exit(returnCode);
}

private static Properties loadProperties(CommandLineArguments commandLineArguments) throws IOException {
    Properties props = new Properties();
    if (commandLineArguments.getPropsFile() != null) {
        FileInputStream in = new FileInputStream(commandLineArguments.getPropsFile());
        props.load(in);
        in.close();
    }

    Hashtable p = System.getProperties();
    for (Enumeration e = p.keys(); e.hasMoreElements();) {
        Object key = e.nextElement();
        props.put(key, p.get(key));
    }

    return props;
}

private static int handleMultipleTests(CommandLineArguments commandLineArguments, Properties props) {
    int returnCode = SUCCESS;
    try {
        BufferedReader reader = new BufferedReader(new FileReader(commandLineArguments.getTestClassName()));
        String line;
        while ((line = reader.readLine()) != null) {
            TestSpec testSpec = TestSpec.parse(line);
            JUnitTest t = new JUnitTest(testSpec.getTestCaseName());
            t.setTodir(new File(testSpec.getToDir()));
            t.setOutfile(testSpec.getOutFile());
            t.setProperties(props);
            int code = launch(t, testSpec.getTestMethodNames(), commandLineArguments.isHaltOnError(), commandLineArguments.isStackFilter(), commandLineArguments.isHaltOnFailure(),
                    commandLineArguments.isShowOutput(), commandLineArguments.isOutputToFormat(),
                    commandLineArguments.isLogTestListenerEvents());
            boolean errorOccurred = (code == ERRORS);
            boolean failureOccurred = (code != SUCCESS);
            if (errorOccurred || failureOccurred) {
                if ((errorOccurred && commandLineArguments.isHaltOnError())
                        || (failureOccurred && commandLineArguments.isHaltOnFailure())) {
                    registerNonCrash();
                    System.exit(code);
                } else {
                    if (code > returnCode) {
                        returnCode = code;
                    }
                    if (commandLineArguments.isLogFailedTests()) {
                        System.out.println("TEST " + t.getName()
                                + " FAILED");
                    }
                }
            }
        }
    } catch (IOException e) {
        e.printStackTrace();
    }
    return returnCode;
}

private static int launchSingleTest(CommandLineArguments commandLineArguments, Properties props) {
    JUnitTest t = new JUnitTest(commandLineArguments.getTestClassName());
    t.setProperties(props);
    return launch(
            t, commandLineArguments.getMethods(), commandLineArguments.isHaltOnError(), commandLineArguments.isStackFilter(), commandLineArguments.isHaltOnFailure(),
            commandLineArguments.isShowOutput(), commandLineArguments.isOutputToFormat(), commandLineArguments.isLogTestListenerEvents());
}