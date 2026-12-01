private void processArgs(String[] args) {
    String searchForThis = null;
    boolean searchForFile = false;
    PrintStream logTo = null;

    for (int i = 0; i < args.length; i++) {
        String arg = args[i];

        if (arg.startsWith("-")) {
            i = handleOption(arg, args, i);
        } else {
            targets.addElement(arg);
        }
    }

    if (msgOutputLevel >= Project.MSG_VERBOSE) {
        printVersion(msgOutputLevel);
    }

    if (buildFile == null) {
        buildFile = findBuildFile(searchForFile, searchForThis);
    }

    validateBuildFile();

    loadPropertyFiles();

    if (msgOutputLevel >= Project.MSG_INFO) {
        System.out.println("Buildfile: " + buildFile);
    }

    if (logTo != null) {
        setSystemOutErr(logTo);
    }
    readyToRun = true;
}

private int handleOption(String arg, String[] args, int i) {
    switch (arg) {
        case "-help":
        case "-h":
            printUsage();
            break;
        case "-version":
            printVersion(msgOutputLevel);
            break;
        case "-diagnostics":
            Diagnostics.doReport(System.out, msgOutputLevel);
            break;
        case "-quiet":
        case "-q":
            msgOutputLevel = Project.MSG_WARN;
            break;
        case "-verbose":
        case "-v":
            msgOutputLevel = Project.MSG_VERBOSE;
            break;
        case "-debug":
        case "-d":
            msgOutputLevel = Project.MSG_DEBUG;
            break;
        case "-noinput":
            allowInput = false;
            break;
        case "-logfile":
        case "-l":
            i++;
            logTo = createLogFile(args[i]);
            break;
        case "-buildfile":
        case "-file":
        case "-f":
            i = handleArgBuildFile(args, i);
            break;
        case "-listener":
            i = handleArgListener(args, i);
            break;
        case "-D":
            i = handleArgDefine(args, i);
            break;
        case "-logger":
            i = handleArgLogger(args, i);
            break;
        case "-inputhandler":
            i = handleArgInputHandler(args, i);
            break;
        case "-emacs":
        case "-e":
            emacsMode = true;
            break;
        case "-projecthelp":
        case "-p":
            projectHelp = true;
            break;
        case "-find":
        case "-s":
            searchForFile = true;
            if (i < args.length - 1) {
                searchForThis = args[++i];
            }
            break;
        case "-propertyfile":
            i = handleArgPropertyFile(args, i);
            break;
        case "-k":
        case "-keep-going":
            keepGoingMode = true;
            break;
        case "-nice":
            i = handleArgNice(args, i);
            break;
        case "-autoproxy":
            proxy = true;
            break;
        default:
            if (LAUNCH_COMMANDS.contains(arg)) {
                throw new BuildException(createLaunchErrorMessage(arg));
            } else {
                throw new BuildException("Unknown argument: " + arg);
            }
    }
    return i;
}

private PrintStream createLogFile(String logFileName) {
    try {
        File logFile = new File(logFileName);
        isLogFileUsed = true;
        return new PrintStream(new FileOutputStream(logFile));
    } catch (IOException ioe) {
        throw new BuildException("Cannot write on the specified log file. Make sure the path exists and you have write permissions.");
    }
}

private String createLaunchErrorMessage(String arg) {
    return "Ant's Main method is being handed an option " + arg + " that is only for the launcher class. This can be caused by a version mismatch between the ant script/.bat file and Ant itself.";
}

private File findBuildFile(boolean searchForFile, String searchForThis) {
    if (searchForFile) {
        return findBuildFile(System.getProperty("user.dir"), searchForThis);
    } else {
        return findDefaultBuildFile();
    }
}

private void validateBuildFile() {
    if (!buildFile.exists()) {
        throw new BuildException("Buildfile: " + buildFile + " does not exist!");
    }

    if (buildFile.isDirectory()) {
        File whatYouMeant = new File(buildFile, "build.xml");
        if (whatYouMeant.isFile()) {
            buildFile = whatYouMeant;
        } else {
            throw new BuildException("What? Buildfile: " + buildFile + " is a dir!");
        }
    }

    buildFile = FileUtils.getFileUtils().normalize(buildFile.getAbsolutePath());
}

private void setSystemOutErr(PrintStream logTo) {
    out = logTo;
    err = logTo;
    System.setOut(out);
    System.setErr(err);
}