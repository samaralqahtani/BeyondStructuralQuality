private void processArgs(String[] args) {
    for (int i = 0; i < args.length; i++) {
        String arg = args[i];
        i = processArg(arg, args, i);
    }

    postProcessArgs();
}

private int processArg(String arg, String[] args, int i) {
    switch (arg) {
        case "-help":
        case "-h":
            justPrintUsage = true;
            break;
        case "-version":
            justPrintVersion = true;
            break;
        case "-diagnostics":
            justPrintDiagnostics = true;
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
            i = handleArgLogFile(args, i);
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
            i = handleArgFind(args, i);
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
            i = handleDefaultArg(arg, args, i);
            break;
    }
    return i;
}

private void postProcessArgs() {
    if (msgOutputLevel >= Project.MSG_VERBOSE || justPrintVersion) {
        printVersion(msgOutputLevel);
    }

    if (justPrintUsage || justPrintVersion || justPrintDiagnostics) {
        if (justPrintUsage) {
            printUsage();
        }
        if (justPrintDiagnostics) {
            Diagnostics.doReport(System.out, msgOutputLevel);
        }
        return;
    }

    if (buildFile == null) {
        handleBuildFileNotFound();
    }

    validateBuildFile();

    if (logTo != null) {
        setLogTo();
    }
    readyToRun = true;
}

// Implement the handleArg* methods here. Each method should handle a specific argument.
// For example, handleArgLogFile should handle the "-logfile" argument.
// These methods should return the updated index i.