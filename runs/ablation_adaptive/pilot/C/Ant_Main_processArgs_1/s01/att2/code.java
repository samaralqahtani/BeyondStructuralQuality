private void processArgs(String[] args) {
    String searchForThis = null;
    boolean searchForFile = false;
    PrintStream logTo = null;

    for (int i = 0; i < args.length; i++) {
        String arg = args[i];

        if (arg.equals("-help") || arg.equals("-h")) {
            printUsage();
            return;
        } else if (arg.equals("-version")) {
            printVersion(Project.MSG_VERBOSE);
            return;
        } else if (arg.equals("-diagnostics")) {
            Diagnostics.doReport(System.out, msgOutputLevel);
            return;
        } else if (arg.equals("-quiet") || arg.equals("-q")) {
            msgOutputLevel = Project.MSG_WARN;
        } else if (arg.equals("-verbose") || arg.equals("-v")) {
            msgOutputLevel = Project.MSG_VERBOSE;
        } else if (arg.equals("-debug") || arg.equals("-d")) {
            msgOutputLevel = Project.MSG_DEBUG;
        } else if (arg.equals("-noinput")) {
            allowInput = false;
        } else if (arg.equals("-logfile") || arg.equals("-l")) {
            i = handleLogFileArg(args, i);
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
        } else if (arg.equals("-autoproxy")) {
            proxy = true;
        } else {
            handleDefaultArg(arg);
        }
    }

    if (msgOutputLevel >= Project.MSG_VERBOSE) {
        printVersion(msgOutputLevel);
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

private void handleDefaultArg(String arg) {
    if (LAUNCH_COMMANDS.contains(arg)) {
        throw new BuildException("Ant's Main method is being handed an option " + arg + " that is only for the launcher class.\nThis can be caused by a version mismatch between the ant script/.bat file and Ant itself.");
    } else if (arg.startsWith("-")) {
        System.err.println("Unknown argument: " + arg);
        printUsage();
        throw new BuildException("");
    } else {
        targets.addElement(arg);
    }
}

private int handleLogFileArg(String[] args, int i) {
    try {
        File logFile = new File(args[i + 1]);
        i++;
        PrintStream logTo = new PrintStream(new FileOutputStream(logFile));
        isLogFileUsed = true;
    } catch (IOException ioe) {
        throw new BuildException("Cannot write on the specified log file. Make sure the path exists and you have write permissions.");
    } catch (ArrayIndexOutOfBoundsException aioobe) {
        throw new BuildException("You must specify a log file when using the -log argument");
    }
    return i;
}

private void handleBuildFile(boolean searchForFile, String searchForThis) {
    if (buildFile == null) {
        if (searchForFile) {
            buildFile = findBuildFile(searchForThis);
        } else {
            buildFile = findDefaultBuildFile();
        }
    }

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
    loadPropertyFiles();

    if (msgOutputLevel >= Project.MSG_INFO) {
        System.out.println("Buildfile: " + buildFile);
    }
}

private File findBuildFile(String searchForThis) {
    File buildFile = findBuildFile(System.getProperty("user.dir"), searchForThis);
    if (buildFile == null) {
        throw new BuildException("Could not locate a build file!");
    }
    return buildFile;
}

private File findDefaultBuildFile() {
    Iterator it = ProjectHelperRepository.getInstance().getHelpers();
    do {
        ProjectHelper helper = (ProjectHelper) it.next();
        File buildFile = new File(helper.getDefaultBuildFile());
        if (msgOutputLevel >= Project.MSG_VERBOSE) {
            System.out.println("Trying the default build file: " + buildFile);
        }
        if (buildFile.exists()) {
            return buildFile;
        }
    } while (it.hasNext());
    throw new BuildException("Could not locate a build file!");
}