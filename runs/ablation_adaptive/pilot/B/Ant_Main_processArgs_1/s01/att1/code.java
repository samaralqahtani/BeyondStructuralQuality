private void processArgs(String[] args) {
    String searchForThis = null;
    boolean searchForFile = false;
    PrintStream logTo = null;

    for (int i = 0; i < args.length; i++) {
        String arg = args[i];
        i = handleArg(arg, args, i);
    }

    if (msgOutputLevel >= Project.MSG_VERBOSE || justPrintVersion) {
        printVersion(msgOutputLevel);
    }

    if (justPrintUsage || justPrintVersion || justPrintDiagnostics) {
        handlePrintOptions();
        return;
    }

    handleBuildFile(searchForFile, searchForThis);

    if (logTo != null) {
        out = logTo;
        err = logTo;
        System.setOut(out);
        System.setErr(err);
    }
    readyToRun = true;
}

private int handleArg(String arg, String[] args, int i) {
    if (arg.equals("-help") || arg.equals("-h")) {
        justPrintUsage = true;
    } else if (arg.equals("-version")) {
        justPrintVersion = true;
    } else if (arg.equals("-diagnostics")) {
        justPrintDiagnostics = true;
    } else if (arg.equals("-quiet") || arg.equals("-q")) {
        msgOutputLevel = Project.MSG_WARN;
    } else if (arg.equals("-verbose") || arg.equals("-v")) {
        msgOutputLevel = Project.MSG_VERBOSE;
    } else if (arg.equals("-debug") || arg.equals("-d")) {
        msgOutputLevel = Project.MSG_DEBUG;
    } else if (arg.equals("-noinput")) {
        allowInput = false;
    } else if (arg.equals("-logfile") || arg.equals("-l")) {
        i = handleArgLogFile(args, i);
    } else if (arg.equals("-buildfile") || arg.equals("-file") || arg.equals("-f")) {
        i = handleArgBuildFile(args, i);
    } else if (arg.equals("-listener")) {
        i = handleArgListener(args, i);
    } else if (arg.startsWith("-D")) {
        i = handleArgDefine(args, i);
    } else if (arg.equals("-logger")) {
        i = handleArgLogger(args, i);
    } else if (arg.equals("-inputhandler")) {
        i = handleArgInputHandler(args, i);
    } else if (arg.equals("-emacs") || arg.equals("-e")) {
        emacsMode = true;
    } else if (arg.equals("-projecthelp") || arg.equals("-p")) {
        projectHelp = true;
    } else if (arg.equals("-find") || arg.equals("-s")) {
        searchForFile = true;
        if (i < args.length - 1) {
            searchForThis = args[++i];
        }
    } else if (arg.startsWith("-propertyfile")) {
        i = handleArgPropertyFile(args, i);
    } else if (arg.equals("-k") || arg.equals("-keep-going")) {
        keepGoingMode = true;
    } else if (arg.equals("-nice")) {
        i = handleArgNice(args, i);
    } else if (LAUNCH_COMMANDS.contains(arg)) {
        handleLaunchCommands(arg);
    } else if (arg.equals("-autoproxy")) {
        proxy = true;
    } else if (arg.startsWith("-")) {
        handleUnknownArg(arg);
    } else {
        targets.addElement(arg);
    }
    return i;
}

private void handlePrintOptions() {
    if (justPrintUsage) {
        printUsage();
    }
    if (justPrintDiagnostics) {
        Diagnostics.doReport(System.out, msgOutputLevel);
    }
}

private void handleBuildFile(boolean searchForFile, String searchForThis) {
    if (buildFile == null) {
        if (searchForFile) {
            buildFile = searchForBuildFile(searchForThis);
        } else {
            buildFile = findDefaultBuildFile();
        }
    }

    validateBuildFile();

    loadPropertyFiles();

    if (msgOutputLevel >= Project.MSG_INFO) {
        System.out.println("Buildfile: " + buildFile);
    }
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

private File searchForBuildFile(String searchForThis) {
    File buildFile = findBuildFile(System.getProperty("user.dir"), searchForThis);
    if (buildFile == null) {
        throw new BuildException("Could not locate a build file!");
    }
    return buildFile;
}

private File findDefaultBuildFile() {
    File buildFile = null;
    Iterator it = ProjectHelperRepository.getInstance().getHelpers();
    do {
        ProjectHelper helper = (ProjectHelper) it.next();
        buildFile = new File(helper.getDefaultBuildFile());
        if (msgOutputLevel >= Project.MSG_VERBOSE) {
            System.out.println("Trying the default build file: " + buildFile);
        }
    } while (!buildFile.exists() && it.hasNext());
    return buildFile;
}

private void handleUnknownArg(String arg) {
    String msg = "Unknown argument: " + arg;
    System.err.println(msg);
    printUsage();
    throw new BuildException("");
}

private void handleLaunchCommands(String arg) {
    String msg = "Ant's Main method is being handed "
            + "an option " + arg + " that is only for the launcher class."
            + "\nThis can be caused by a version mismatch between "
            + "the ant script/.bat file and Ant itself.";
    throw new BuildException(msg);
}

private int handleArgLogFile(String[] args, int i) {
    try {
        File logFile = new File(args[i + 1]);
        i++;
        logTo = new PrintStream(new FileOutputStream(logFile));
        isLogFileUsed = true;
    } catch (IOException ioe) {
        String msg = "Cannot write on the specified log file. "
                + "Make sure the path exists and you have write "
                + "permissions.";
        throw new BuildException(msg);
    } catch (ArrayIndexOutOfBoundsException aioobe) {
        String msg = "You must specify a log file when "
                + "using the -log argument";
        throw new BuildException(msg);
    }
    return i;
}