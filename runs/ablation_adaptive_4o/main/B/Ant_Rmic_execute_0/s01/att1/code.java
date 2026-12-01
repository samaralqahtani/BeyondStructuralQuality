public void execute() throws BuildException {
    try {
        validateOutputDir();
        logVerifyOption();

        RmicAdapter adapter = getRmicAdapter();
        adapter.setRmic(this);

        setupClassLoader(adapter);

        if (classname == null) {
            scanBaseDir(adapter);
        } else {
            processClassname(adapter);
        }

        int fileCount = compileList.size();
        if (fileCount > 0) {
            logCompilationStart(fileCount);
            logFileList(fileCount);

            if (!adapter.execute()) {
                throw new BuildException(ERROR_RMIC_FAILED, getLocation());
            }

            moveGeneratedSources(adapter, fileCount);
        }
    } finally {
        cleanup();
    }
}

private void validateOutputDir() throws BuildException {
    compileList.clear();
    File outputDir = getOutputDir();
    if (outputDir == null) {
        throw new BuildException(ERROR_BASE_NOT_SET, getLocation());
    }
    if (!outputDir.exists()) {
        throw new BuildException(ERROR_NO_BASE_EXISTS + outputDir, getLocation());
    }
    if (!outputDir.isDirectory()) {
        throw new BuildException(ERROR_NOT_A_DIR + outputDir, getLocation());
    }
}

private void logVerifyOption() {
    if (verify) {
        log("Verify has been turned on.", Project.MSG_VERBOSE);
    }
}

private RmicAdapter getRmicAdapter() {
    return nestedAdapter != null ? nestedAdapter :
            RmicAdapterFactory.getRmic(getCompiler(), this, createCompilerClasspath());
}

private void setupClassLoader(RmicAdapter adapter) {
    Path classpath = adapter.getClasspath();
    loader = getProject().createClassLoader(classpath);
}

private void scanBaseDir(RmicAdapter adapter) {
    DirectoryScanner ds = getDirectoryScanner(baseDir);
    String[] files = ds.getIncludedFiles();
    scanDir(baseDir, files, adapter.getMapper());
}

private void processClassname(RmicAdapter adapter) {
    String path = classname.replace('.', File.separatorChar) + ".class";
    File f = new File(baseDir, path);
    if (f.isFile()) {
        scanDir(baseDir, new String[]{path}, adapter.getMapper());
    } else {
        compileList.add(classname);
    }
}

private void logCompilationStart(int fileCount) {
    log("RMI Compiling " + fileCount + " class" + (fileCount > 1 ? "es" : "") +
            " to " + getOutputDir(), Project.MSG_INFO);
}

private void logFileList(int fileCount) {
    if (listFiles) {
        for (int i = 0; i < fileCount; i++) {
            log(compileList.get(i).toString());
        }
    }
}

private void moveGeneratedSources(RmicAdapter adapter, int fileCount) {
    if (sourceBase != null && !getOutputDir().equals(sourceBase) && !idl) {
        for (int j = 0; j < fileCount; j++) {
            moveGeneratedFile(getOutputDir(), sourceBase, 
                              (String) compileList.elementAt(j), adapter);
        }
    } else if (idl) {
        log("Cannot determine source files in idl mode.", Project.MSG_WARN);
        log("sourcebase attribute will be ignored.", Project.MSG_WARN);
    }
}