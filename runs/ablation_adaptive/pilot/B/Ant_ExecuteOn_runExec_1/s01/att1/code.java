protected void runExec(Execute exe) throws BuildException {
    int totalFiles = 0;
    int totalDirs = 0;
    boolean haveExecuted = false;
    try {
        Vector<String> fileNames = new Vector<>();
        Vector<File> baseDirs = new Vector<>();
        for (AbstractFileSet fs : filesets) {
            String currentType = checkType(fs);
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
            logExecution(totalFiles, totalDirs);
        }
    } catch (IOException e) {
        throw new BuildException("Execute failed: " + e, e, getLocation());
    } finally {
        logFlush();
        redirector.setAppendProperties(false);
        redirector.setProperties();
    }
}

private String checkType(AbstractFileSet fs) {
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
        for (String value : s) {
            totalFiles++;
            fileNames.addElement(value);
            baseDirs.addElement(base);
        }
    }
    return totalFiles;
}

private int processDirs(String currentType, File base, DirectoryScanner ds, Vector<String> fileNames, Vector<File> baseDirs) {
    int totalDirs = 0;
    if (!FileDirBoth.FILE.equals(currentType)) {
        String[] s = getDirs(base, ds);
        for (String value : s) {
            totalDirs++;
            fileNames.addElement(value);
            baseDirs.addElement(base);
        }
    }
    return totalDirs;
}

private boolean executeNonParallel(Execute exe, Vector<String> fileNames, Vector<File> baseDirs, boolean haveExecuted) throws IOException {
    String[] s = new String[fileNames.size()];
    fileNames.copyInto(s);
    for (String value : s) {
        String[] command = getCommandline(value, baseDirs.elementAt(fileNames.indexOf(value)));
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
    fileNames.removeAllElements();
    baseDirs.removeAllElements();
    return haveExecuted;
}

private boolean processResources(Execute exe, int totalFiles, int totalDirs, boolean haveExecuted) throws IOException {
    Iterator<Resource> iter = resources.iterator();
    while (iter.hasNext()) {
        Resource res = iter.next();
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
        if ((!res.isDirectory() || !res.isExists()) && !FileDirBoth.DIR.equals(type)) {
            totalFiles++;
        } else if (res.isDirectory() && !FileDirBoth.FILE.equals(type)) {
            totalDirs++;
        } else {
            continue;
        }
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
    }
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