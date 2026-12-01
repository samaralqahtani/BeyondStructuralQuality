protected void runExec(Execute exe) throws BuildException {
    int totalFiles = 0;
    int totalDirs = 0;
    boolean haveExecuted = false;
    try {
        Vector<String> fileNames = new Vector<>();
        Vector<File> baseDirs = new Vector<>();
        haveExecuted = processFileSets(exe, totalFiles, totalDirs, haveExecuted, fileNames, baseDirs);
        haveExecuted = processResources(exe, totalFiles, totalDirs, haveExecuted, fileNames, baseDirs);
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

private boolean processFileSets(Execute exe, int totalFiles, int totalDirs, boolean haveExecuted, Vector<String> fileNames, Vector<File> baseDirs) throws IOException {
    final int size = filesets.size();
    for (int i = 0; i < size; i++) {
        AbstractFileSet fs = (AbstractFileSet) filesets.elementAt(i);
        String currentType = determineType(fs);
        File base = fs.getDir(getProject());
        DirectoryScanner ds = fs.getDirectoryScanner(getProject());
        totalFiles = processFiles(currentType, fileNames, baseDirs, base, ds, totalFiles);
        totalDirs = processDirs(currentType, fileNames, baseDirs, base, ds, totalDirs);
        if (fileNames.size() == 0 && skipEmpty) {
            logSkippingFileset(currentType, ds, base);
            continue;
        }
        if (!parallel) {
            haveExecuted = executeCommands(exe, haveExecuted, fileNames, baseDirs);
        }
    }
    return haveExecuted;
}

private boolean processResources(Execute exe, int totalFiles, int totalDirs, boolean haveExecuted, Vector<String> fileNames, Vector<File> baseDirs) throws IOException {
    if (resources != null) {
        Iterator iter = resources.iterator();
        while (iter.hasNext()) {
            Resource res = (Resource) iter.next();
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
            totalFiles = processResourceFiles(res, totalFiles, baseDirs, fileNames, name, base);
            totalDirs = processResourceDirs(res, totalDirs, baseDirs, fileNames, name, base);
            if (!parallel) {
                haveExecuted = executeCommands(exe, haveExecuted, fileNames, baseDirs);
            }
        }
    }
    return haveExecuted;
}

private String determineType(AbstractFileSet fs) {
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

private int processFiles(String currentType, Vector<String> fileNames, Vector<File> baseDirs, File base, DirectoryScanner ds, int totalFiles) {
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

private int processDirs(String currentType, Vector<String> fileNames, Vector<File> baseDirs, File base, DirectoryScanner ds, int totalDirs) {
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

private boolean executeCommands(Execute exe, boolean haveExecuted, Vector<String> fileNames, Vector<File> baseDirs) throws IOException {
    String[] s = new String[fileNames.size()];
    fileNames.copyInto(s);
    for (String value : s) {
        String[] command = getCommandline(value, baseDirs.firstElement());
        log(Commandline.describeCommand(command), Project.MSG_VERBOSE);
        exe.setCommandline(command);
        configureRedirector(value);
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

private void configureRedirector(String name) {
    if (redirectorElement != null) {
        setupRedirector();
        redirectorElement.configure(redirector, name);
    }
}

private int processResourceFiles(Resource res, int totalFiles, Vector<File> baseDirs, Vector<String> fileNames, String name, File base) {
    if ((!res.isDirectory() || !res.isExists()) && !FileDirBoth.DIR.equals(type)) {
        totalFiles++;
        baseDirs.add(base);
        fileNames.add(name);
    }
    return totalFiles;
}

private int processResourceDirs(Resource res, int totalDirs, Vector<File> baseDirs, Vector<String> fileNames, String name, File base) {
    if (res.isDirectory() && !FileDirBoth.FILE.equals(type)) {
        totalDirs++;
        baseDirs.add(base);
        fileNames.add(name);
    }
    return totalDirs;
}

private void logAppliedMessage(int totalFiles, int totalDirs) {
    log("Applied " + cmdl.getExecutable() + " to "
            + totalFiles + " file"
            + (totalFiles != 1 ? "s" : "") + " and "
            + totalDirs + " director"
            + (totalDirs != 1 ? "ies" : "y") + ".",
            verbose ? Project.MSG_INFO : Project.MSG_VERBOSE);
}