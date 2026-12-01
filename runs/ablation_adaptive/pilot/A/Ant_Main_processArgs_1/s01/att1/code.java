private void processArgs(String[] args) {
    for (int i = 0; i < args.length; i++) {
        String arg = args[i];
        switch (arg) {
            case "-help":
            case "-h":
                printUsage();
                break;
            case "-version":
                printVersion();
                break;
            case "-diagnostics":
                printDiagnostics();
                break;
            case "-quiet":
            case "-q":
                setMsgOutputLevel(Project.MSG_WARN);
                break;
            case "-verbose":
            case "-v":
                setMsgOutputLevel(Project.MSG_VERBOSE);
                break;
            case "-debug":
            case "-d":
                setMsgOutputLevel(Project.MSG_DEBUG);
                break;
            case "-noinput":
                disallowInput();
                break;
            case "-logfile":
            case "-l":
                i = handleLogFile(args, i);
                break;
            case "-buildfile":
            case "-file":
            case "-f":
                i = handleBuildFile(args, i);
                break;
            case "-listener":
                i = handleListener(args, i);
                break;
            case "-D":
                i = handleDefine(args, i);
                break;
            case "-logger":
                i = handleLogger(args, i);
                break;
            case "-inputhandler":
                i = handleInputHandler(args, i);
                break;
            case "-emacs":
            case "-e":
                enableEmacsMode();
                break;
            case "-projecthelp":
            case "-p":
                enableProjectHelp();
                break;
            case "-find":
            case "-s":
                i = handleFind(args, i);
                break;
            case "-propertyfile":
                i = handlePropertyFile(args, i);
                break;
            case "-k":
            case "-keep-going":
                enableKeepGoingMode();
                break;
            case "-nice":
                i = handleNice(args, i);
                break;
            case "-autoproxy":
                enableProxy();
                break;
            default:
                i = handleDefault(arg, i);
                break;
        }
    }
    postProcessArgs();
}