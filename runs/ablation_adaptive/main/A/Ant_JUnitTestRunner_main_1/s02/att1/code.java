public static void main(String[] args) throws IOException {
    if (args.length == 0) {
        System.err.println("required argument TestClassName missing");
        System.exit(ERRORS);
    }

    CommandLineArguments commandLineArguments = new CommandLineArguments(args);
    Properties props = commandLineArguments.getProperties();

    if (commandLineArguments.isMultipleTests()) {
        executeMultipleTests(commandLineArguments, props);
    } else {
        executeSingleTest(commandLineArguments, props);
    }

    registerNonCrash();
    System.exit(commandLineArguments.getReturnCode());
}

private static void executeMultipleTests(CommandLineArguments commandLineArguments, Properties props) {
    try {
        BufferedReader reader = new BufferedReader(new FileReader(commandLineArguments.getArgs()[0]));
        String line;
        while ((line = reader.readLine()) != null) {
            TestDetails testDetails = new TestDetails(line);
            JUnitTest t = new JUnitTest(testDetails.getTestCaseName());
            t.setTodir(new File(testDetails.getDir()));
            t.setOutfile(testDetails.getOutfile());
            t.setProperties(props);
            int code = launch(t, testDetails.getTestMethodNames(), commandLineArguments);
            commandLineArguments.updateReturnCode(code);
            if (commandLineArguments.isTestFailed(code)) {
                System.out.println("TEST " + t.getName() + " FAILED");
            }
        }
    } catch (IOException e) {
        e.printStackTrace();
    }
}

private static void executeSingleTest(CommandLineArguments commandLineArguments, Properties props) {
    JUnitTest t = new JUnitTest(commandLineArguments.getArgs()[0]);
    t.setProperties(props);
    int returnCode = launch(t, commandLineArguments.getMethods(), commandLineArguments);
    commandLineArguments.setReturnCode(returnCode);
}

private static int launch(JUnitTest t, String[] methods, CommandLineArguments commandLineArguments) {
    // implementation of launch method
}