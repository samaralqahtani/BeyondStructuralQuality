protected void runExec(Execute exe) throws BuildException {
    int totalFiles = 0;
    int totalDirs = 0;
    boolean haveExecuted = false;
    try {
        List<String> fileNames = new ArrayList<>();
        List<File> baseDirs = new ArrayList<>();
        for (AbstractFileSet fs : filesets) {
            String currentType = checkDirSetType(fs);
            File base = fs.getDir(getProject());
            DirectoryScanner ds = fs.getDirectoryScanner(getProject());
            totalFiles += processFiles(currentType, base, ds, fileNames, baseDirs);
            totalDirs += processDirs(currentType, base, ds, fileNames, baseDirs);
            if (fileNames.isEmpty() && skipEmpty) {
                logSkippingFileset(currentType, ds, base);
                continue;
            }
            if (!parallel) {
                haveExecuted = executeCommands(exe, fileNames, baseDirs, haveExecuted);
            }
        }
        if (resources != null) {
            haveExecuted = processResources(exe, totalFiles, totalDirs, haveExecuted);
        }
        if (parallel && (!fileNames.isEmpty() || !skipEmpty)) {
            runParallel(exe, fileNames, baseDirs);
            haveExecuted = true;
        }
        if (haveExecuted) {
            logExecution(totalFiles, totalDirs);
        }
    } catch (IOException e) {
        throw new BuildException("Execute failed: " + e, e, getLocation());
    } finally {
        // close the output file if required
        logFlush();
        redirector.setAppendProperties(false);
        redirector.setProperties();
    }
}

private String checkDirSetType(AbstractFileSet fs) {
    String currentType = type;
    if (fs instanceof DirSet && !FileDirBoth.DIR.equals(type)) {
        log("Found a nested dirset but type is " + type + ". "
                + "Temporarily switching to type=\"dir\" on the"
                + " assumption that you really did mean"
                + " <dirset> not <fileset>.", Project.MSG_DEBUG);
        currentType = FileDirBoth.DIR;
    }
    return currentType;
}

private int processFiles(String currentType, File base, DirectoryScanner ds, List<String> fileNames, List<File> baseDirs) {
    int totalFiles = 0;
    if (!FileDirBoth.DIR.equals(currentType)) {
        String[] s = getFiles(base, ds);
        totalFiles += s.length;
        fileNames.addAll(Arrays.asList(s));
        Collections.fill(baseDirs, base);
    }
    return totalFiles;
}

private int processDirs(String currentType, File base, DirectoryScanner ds, List<String> fileNames, List<File> baseDirs) {
    int totalDirs = 0;
    if (!FileDirBoth.FILE.equals(currentType)) {
        String[] s = getDirs(base, ds);
        totalDirs += s.length;
        fileNames.addAll(Arrays.asList(s));
        Collections.fill(baseDirs, base);
    }
    return totalDirs;
}

private boolean executeCommands(Execute exe, List<String> fileNames, List<File> baseDirs, boolean haveExecuted) throws IOException {
    String[] s = fileNames.toArray(new String[0]);
    for (String value : s) {
        String[] command = getCommandline(value, baseDirs.get(0));
        log(Commandline.describeCommand(command), Project.MSG_VERBOSE);
        exe.setCommandline(command);
        if (redirectorElement != null) {
            setupRedirector();
            redirectorElement.configure(redirector, value);
        }
        if (redirectorElement != null || haveExecuted) {
            exe.setStreamHandler(redirector.createHandler());
        }
        runExecute(exe);
        haveExecuted = true;
    }
    fileNames.clear();
    baseDirs.clear();
    return haveExecuted;
}

private void logExecution(int totalFiles, int totalDirs) {
    log("Applied " + cmdl.getExecutable() + " to "
            + totalFiles + " file"
            + (totalFiles != 1 ? "s" : "") + " and "
            + totalDirs + " director"
            + (totalDirs != 1 ? "ies" : "y") + ".",
            verbose ? Project.MSG_INFO : Project.MSG_VERBOSE);
}

private boolean processResources(Execute exe, int totalFiles, int totalDirs, boolean haveExecuted) throws IOException {
    for (Resource res : resources) {
        if (!res.isExists() && ignoreMissing) {
            continue;
        }
        File base = null;
        String name = res.getName();
        FileProvider fp = res.as(FileProvider.class);
        if (fp != null) {
            FileResource fr = ResourceUtils.asFileResource(fp);
            base = fr.getBaseDir();
            if (base == null) {
                name = fr.getFile().getAbsolutePath();
            }
        }
        if (restrict(new String[]{name}, base).length == 0) {
            continue;
        }
        totalFiles = processResourceFiles(res, totalFiles);
        totalDirs = processResourceDirs(res, totalDirs);
        if (!parallel) {
            haveExecuted = executeResourceCommands(exe, name, base, haveExecuted);
        }
    }
    return haveExecuted;
}

private int processResourceFiles(Resource res, int totalFiles) {
    if ((!res.isDirectory() || !res.isExists()) && !FileDirBoth.DIR.equals(type)) {
        totalFiles++;
    }
    return totalFiles;
}

private int processResourceDirs(Resource res, int totalDirs) {
    if (res.isDirectory() && !FileDirBoth.FILE.equals(type)) {
        totalDirs++;
    }
    return totalDirs;
}

private boolean executeResourceCommands(Execute exe, String name, File base, boolean haveExecuted) throws IOException {
    String[] command = getCommandline(name, base);
    log(Commandline.describeCommand(command), Project.MSG_VERBOSE);
    exe.setCommandline(command);
    if (redirectorElement != null) {
        setupRedirector();
        redirectorElement.configure(redirector, name);
    }
    if (redirectorElement != null || haveExecuted) {
        exe.setStreamHandler(redirector.createHandler());
    }
    runExecute(exe);
    haveExecuted = true;
    return haveExecuted;
}