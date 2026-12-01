protected void runExec(Execute exe) throws BuildException {
    int totalFiles = 0;
    int totalDirs = 0;
    boolean haveExecuted = false;
    try {
        Vector<String> fileNames = new Vector<>();
        Vector<File> baseDirs = new Vector<>();
        for (AbstractFileSet fs : filesets) {
            String currentType = determineCurrentType(fs);
            File base = fs.getDir(getProject());
            DirectoryScanner ds = fs.getDirectoryScanner(getProject());
            totalFiles += processFiles(currentType, base, ds, fileNames, baseDirs);
            totalDirs += processDirs(currentType, base, ds, fileNames, baseDirs);
            if (fileNames.size() == 0 && skipEmpty) {
                logSkippingFileset(currentType, ds, base);
                continue;
            }
            if (!parallel) {
                haveExecuted = executeNonParallel(exe, fileNames, baseDirs, haveExecuted);
            }
        }
        if (resources != null) {
            haveExecuted = processResources(exe, totalFiles, totalDirs, haveExecuted);
        }
        if (parallel && (fileNames.size() > 0 || !skipEmpty)) {
            runParallel(exe, fileNames, baseDirs);
            haveExecuted = true;
        }
        if (haveExecuted) {
            logAppliedMessage(totalFiles, totalDirs);
        }
    } catch (IOException e) {
        throw new BuildException("Execute failed: " + e, e, getLocation());
    } finally {
        logFlush();
        redirector.setAppendProperties(false);
        redirector.setProperties();
    }
}

private String determineCurrentType(AbstractFileSet fs) {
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

private int processFiles(String currentType, File base, DirectoryScanner ds, Vector<String> fileNames, Vector<File> baseDirs) {
    int totalFiles = 0;
    if (!FileDirBoth.DIR.equals(currentType)) {
        String[] s = getFiles(base, ds);
        totalFiles += s.length;
        fileNames.addAll(Arrays.asList(s));
        baseDirs.addAll(Collections.nCopies(s.length, base));
    }
    return totalFiles;
}

private int processDirs(String currentType, File base, DirectoryScanner ds, Vector<String> fileNames, Vector<File> baseDirs) {
    int totalDirs = 0;
    if (!FileDirBoth.FILE.equals(currentType)) {
        String[] s = getDirs(base, ds);
        totalDirs += s.length;
        fileNames.addAll(Arrays.asList(s));
        baseDirs.addAll(Collections.nCopies(s.length, base));
    }
    return totalDirs;
}

private boolean executeNonParallel(Execute exe, Vector<String> fileNames, Vector<File> baseDirs, boolean haveExecuted) throws IOException {
    for (String fileName : fileNames) {
        String[] command = getCommandline(fileName, baseDirs.firstElement());
        log(Commandline.describeCommand(command), Project.MSG_VERBOSE);
        exe.setCommandline(command);
        if (redirectorElement != null) {
            setupRedirector();
            redirectorElement.configure(redirector, fileName);
        }
        if (redirectorElement != null || haveExecuted) {
            exe.setStreamHandler(redirector.createHandler());
        }
        runExecute(exe);
        haveExecuted = true;
    }
    fileNames.removeAllElements();
    baseDirs.removeAllElements();
    return haveExecuted;
}

private boolean processResources(Execute exe, int totalFiles, int totalDirs, boolean haveExecuted) throws IOException {
    for (Resource res : resources) {
        if (!res.isExists() && ignoreMissing) {
            continue;
        }
        File base = null;
        String name = res.getName();
        FileProvider fp = (FileProvider) res.as(FileProvider.class);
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
        if ((!res.isDirectory() || !res.isExists()) && !FileDirBoth.DIR.equals(type)) {
            totalFiles++;
        } else if (res.isDirectory() && !FileDirBoth.FILE.equals(type)) {
            totalDirs++;
        } else {
            continue;
        }
        haveExecuted = executeResource(exe, base, name, haveExecuted);
    }
    return haveExecuted;
}

private boolean executeResource(Execute exe, File base, String name, boolean haveExecuted) throws IOException {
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
    return true;
}

private void logAppliedMessage(int totalFiles, int totalDirs) {
    log("Applied " + cmdl.getExecutable() + " to "
            + totalFiles + " file"
            + (totalFiles != 1 ? "s" : "") + " and "
            + totalDirs + " director"
            + (totalDirs != 1 ? "ies" : "y") + ".",
            verbose ? Project.MSG_INFO : Project.MSG_VERBOSE);
}