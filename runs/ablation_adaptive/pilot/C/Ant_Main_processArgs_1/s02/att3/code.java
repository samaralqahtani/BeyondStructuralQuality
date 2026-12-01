private void processArgs(String[] args) {
    String searchForThis = null;
    boolean searchForFile = false;
    PrintStream logTo = null;

    for (int i = 0; i < args.length; i++) {
        String arg = args[i];

        if (arg.startsWith("-")) {
            i = handleArg(arg, args, i);
        } else {
            targets.addElement(arg);
        }
    }

    if (msgOutputLevel >= Project.MSG_VERBOSE) {
        printVersion(msgOutputLevel);
    }

    if (buildFile == null) {
        buildFile = determineBuildFile(searchForFile, searchForThis);
    }

    validateBuildFile();

    loadPropertyFiles();

    if (msgOutputLevel >= Project.MSG_INFO) {
        System.out.println("Buildfile: " + buildFile);
    }

    if (logTo != null) {
        setLogTo(logTo);
    }
    readyToRun = true;
}

private int handleArg(String arg, String[] args, int i) {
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
            i = handleLogFileArg(args, i);
            break;
        case "-buildfile":
        case "-file":
        case "-f":
            i = handleArgBuildFile(args, i);
            break;
        case "-listener":
            i = handleArgListener(args, i);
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
                handleLaunchCommandArg(arg);
            } else {
                handleUnknownArg(arg);
            }
            break;
    }
    return i;
}

private void validateBuildFile() {
    if (!buildFile.exists()) {
        System.out.println("Buildfile: " + buildFile + " does not exist!");
        throw new BuildException("Build failed");
    }

    if (buildFile.isDirectory()) {
        File whatYouMeant = new File(buildFile, "build.xml");
        if (whatYouMeant.isFile()) {
            buildFile = whatYouMeant;
        } else {
            System.out.println("What? Buildfile: " + buildFile + " is a dir!");
            throw new BuildException("Build failed");
        }
    }

    buildFile = FileUtils.getFileUtils().normalize(buildFile.getAbsolutePath());
}

private void setLogTo(PrintStream logTo) {
    out = logTo;
    err = logTo;
    System.setOut(out);
    System.setErr(err);
}