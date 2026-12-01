private void processArgs(String[] args) {
    String searchForThis = null;
    boolean searchForFile = false;
    PrintStream logTo = null;

    for (int i = 0; i < args.length; i++) {
        String arg = args[i];
        switch (arg) {
            case "-help":
            case "-h":
                printUsage();
                return;
            case "-version":
                printVersion(Project.MSG_VERBOSE);
                return;
            case "-diagnostics":
                Diagnostics.doReport(System.out, msgOutputLevel);
                return;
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