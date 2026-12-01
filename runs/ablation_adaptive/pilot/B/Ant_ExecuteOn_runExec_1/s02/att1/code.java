protected void runExec(Execute exe) throws BuildException {
    int totalFiles = 0;
    int totalDirs = 0;
    boolean haveExecuted = false;
    try {
        Vector fileNames = new Vector();
        Vector baseDirs = new Vector();
        totalFiles = processFileSets(exe, totalFiles, fileNames, baseDirs);
        totalDirs = processResources(exe, totalDirs, fileNames, baseDirs);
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
        // close the output file if required
        logFlush();
        redirector.setAppendProperties(false);
        redirector.setProperties();
    }
}

private int processFileSets(Execute exe, int totalFiles, Vector fileNames, Vector baseDirs) throws IOException {
    final int size = filesets.size();
    for (int i = 0; i < size; i++) {
        String currentType = type;
        AbstractFileSet fs = (AbstractFileSet) filesets.elementAt(i);
        currentType = handleDirSet(fs, currentType);
        File base = fs.getDir(getProject());
        DirectoryScanner ds = fs.getDirectoryScanner(getProject());
        totalFiles = handleFilesAndDirs(currentType, base, ds, totalFiles, fileNames, baseDirs);
        if (fileNames.size() == 0 && skipEmpty) {
            logSkippingFileset(currentType, ds, base);
            continue;
        }
        if (!parallel) {
            totalFiles = executeForFileNames(exe, fileNames, baseDirs, totalFiles);
        }
    }
    return totalFiles;
}

private String handleDirSet(AbstractFileSet fs, String currentType) {
    if (fs instanceof DirSet && !FileDirBoth.DIR.equals(type)) {
        log("Found a nested dirset but type is " + type + ". "
                + "Temporarily switching to type=\"dir\" on the"
                + " assumption that you really did mean"
                + " <dirset> not <fileset>.", Project.MSG_DEBUG);
        currentType = FileDirBoth.DIR;
    }
    return currentType;
}

private int handleFilesAndDirs(String currentType, File base, DirectoryScanner ds, int totalFiles, Vector fileNames, Vector baseDirs) {
    if (!FileDirBoth.DIR.equals(currentType)) {
        totalFiles = addFilesToVector(base, ds, totalFiles, fileNames, baseDirs);
    }
    if (!FileDirBoth.FILE.equals(currentType)) {
        totalFiles = addDirsToVector(base, ds, totalFiles, fileNames, baseDirs);
    }
    return totalFiles;
}

private int addFilesToVector(File base, DirectoryScanner ds, int totalFiles, Vector fileNames, Vector baseDirs) {
    String[] s = getFiles(base, ds);
    for (int j = 0; j < s.length; j++) {
        totalFiles++;
        fileNames.addElement(s[j]);
        baseDirs.addElement(base);
    }
    return totalFiles;
}

private int addDirsToVector(File base, DirectoryScanner ds, int totalFiles, Vector fileNames, Vector baseDirs) {
    String[] s = getDirs(base, ds);
    for (int j = 0; j < s.length; j++) {
        totalFiles++;
        fileNames.addElement(s[j]);
        baseDirs.addElement(base);
    }
    return totalFiles;
}

private int executeForFileNames(Execute exe, Vector fileNames, Vector baseDirs, int totalFiles) throws IOException {
    String[] s = new String[fileNames.size()];
    fileNames.copyInto(s);
    for (int j = 0; j < s.length; j++) {
        String[] command = getCommandline(s[j], baseDirs.elementAt(j));
        log(Commandline.describeCommand(command), Project.MSG_VERBOSE);
        exe.setCommandline(command);
        setupAndRunExecute(exe, s[j]);
        totalFiles++;
    }
    fileNames.removeAllElements();
    baseDirs.removeAllElements();
    return totalFiles;
}

private void setupAndRunExecute(Execute exe, String s) throws IOException {
    if (redirectorElement != null) {
        setupRedirector();
        redirectorElement.configure(redirector, s);
    }
    if (redirectorElement != null) {
        // need to reset the stream handler to restart
        // reading of pipes;
        // go ahead and do it always w/ nested redirectors
        exe.setStreamHandler(redirector.createHandler());
    }
    runExecute(exe);
}

private int processResources(Execute exe, int totalDirs, Vector fileNames, Vector baseDirs) throws IOException {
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
            totalDirs = handleResourceType(res, totalDirs, fileNames, baseDirs, name, base);
        }
    }
    return totalDirs;
}

private int handleResourceType(Resource res, int totalDirs, Vector fileNames, Vector baseDirs, String name, File base) throws IOException {
    if ((!res.isDirectory() || !res.isExists()) && !FileDirBoth.DIR.equals(type)) {
        totalDirs++;
        baseDirs.add(base);
        fileNames.add(name);
        if (!parallel) {
            executeForResource(exe, name, base);
            totalDirs++;
            fileNames.removeAllElements();
            baseDirs.removeAllElements();
        }
    } else if (res.isDirectory() && !FileDirBoth.FILE.equals(type)) {
        totalDirs++;
        baseDirs.add(base);
        fileNames.add(name);
    }
    return totalDirs;
}

private void executeForResource(Execute exe, String name, File base) throws IOException {
    String[] command = getCommandline(name, base);
    log(Commandline.describeCommand(command), Project.MSG_VERBOSE);
    exe.setCommandline(command);
    setupAndRunExecute(exe, name);
}

private void logAppliedMessage(int totalFiles, int totalDirs) {
    log("Applied " + cmdl.getExecutable() + " to "
            + totalFiles + " file"
            + (totalFiles != 1 ? "s" : "") + " and "
            + totalDirs + " director"
            + (totalDirs != 1 ? "ies" : "y") + ".",
            verbose ? Project.MSG_INFO : Project.MSG_VERBOSE);
}