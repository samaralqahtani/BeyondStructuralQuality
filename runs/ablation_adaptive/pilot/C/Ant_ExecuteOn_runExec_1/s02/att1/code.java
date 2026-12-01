protected void runExec(Execute exe) throws BuildException {
    int totalFiles = 0;
    int totalDirs = 0;
    boolean haveExecuted = false;
    try {
        Vector<String> fileNames = new Vector<>();
        Vector<File> baseDirs = new Vector<>();
        for (Object fileset : filesets) {
            AbstractFileSet fs = (AbstractFileSet) fileset;
            String currentType = adjustTypeForDirSet(fs);
            File base = fs.getDir(getProject());
            DirectoryScanner ds = fs.getDirectoryScanner(getProject());
            totalFiles += processFiles(currentType, fileNames, baseDirs, base, ds);
            totalDirs += processDirs(currentType, fileNames, baseDirs, base, ds);
            if (fileNames.size() == 0 && skipEmpty) {
                logSkippingFileset(currentType, ds, base);
                continue;
            }
            if (!parallel) {
                executeNonParallel(exe, fileNames, baseDirs);
            }
        }
        if (resources != null) {
            processResources(exe, totalFiles, totalDirs);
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
        closeOutputFile();
    }
}

private String adjustTypeForDirSet(AbstractFileSet fs) {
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

private int processFiles(String currentType, Vector<String> fileNames, Vector<File> baseDirs, File base, DirectoryScanner ds) {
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

private int processDirs(String currentType, Vector<String> fileNames, Vector<File> baseDirs, File base, DirectoryScanner ds) {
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

private void executeNonParallel(Execute exe, Vector<String> fileNames, Vector<File> baseDirs) throws IOException {
    String[] s = new String[fileNames.size()];
    fileNames.copyInto(s);
    for (String value : s) {
        String[] command = getCommandline(value, baseDirs.firstElement());
        log(Commandline.describeCommand(command), Project.MSG_VERBOSE);
        exe.setCommandline(command);
        if (redirectorElement != null) {
            setupRedirector();
            redirectorElement.configure(redirector, value);
        }
        if (redirectorElement != null) {
            exe.setStreamHandler(redirector.createHandler());
        }
        runExecute(exe);
    }
    fileNames.removeAllElements();
    baseDirs.removeAllElements();
}

private void processResources(Execute exe, int totalFiles, int totalDirs) throws IOException {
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
        if ((!res.isDirectory() || !res.isExists()) && !FileDirBoth.DIR.equals(type)) {
            totalFiles++;
        } else if (res.isDirectory() && !FileDirBoth.FILE.equals(type)) {
            totalDirs++;
        } else {
            continue;
        }
        executeNonParallel(exe, new Vector<>(Collections.singletonList(name)), new Vector<>(Collections.singletonList(base)));
    }
}

private void logAppliedMessage(int totalFiles, int totalDirs) {
    log("Applied " + cmdl.getExecutable() + " to "
            + totalFiles + " file"
            + (totalFiles != 1 ? "s" : "") + " and "
            + totalDirs + " director"
            + (totalDirs != 1 ? "ies" : "y") + ".",
            verbose ? Project.MSG_INFO : Project.MSG_VERBOSE);
}

private void closeOutputFile() {
    logFlush();
    redirector.setAppendProperties(false);
    redirector.setProperties();
}