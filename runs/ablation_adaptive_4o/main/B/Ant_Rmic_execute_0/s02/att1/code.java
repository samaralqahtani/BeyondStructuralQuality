public void execute() throws BuildException {
    try {
        validateOutputDir();
        logVerifyOption();

        RmicAdapter adapter = initializeRmicAdapter();
        setupClassLoader(adapter);

        if (classname == null) {
            scanBaseDir(adapter);
        } else {
            handleSpecificClassname(adapter);
        }

        processCompileList(adapter);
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

private RmicAdapter initializeRmicAdapter() {
    RmicAdapter adapter = (nestedAdapter != null) ? nestedAdapter
            : RmicAdapterFactory.getRmic(getCompiler(), this, createCompilerClasspath());
    adapter.setRmic(this);
    return adapter;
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

private void handleSpecificClassname(RmicAdapter adapter) {
    String path = classname.replace('.', File.separatorChar) + ".class";
    File classFile = new File(baseDir, path);

    if (classFile.isFile()) {
        scanDir(baseDir, new String[]{path}, adapter.getMapper());
    } else {
        compileList.add(classname);
    }
}

private void processCompileList(RmicAdapter adapter) throws BuildException {
    int fileCount = compileList.size();

    if (fileCount > 0) {
        logCompileDetails(fileCount);
        listFilesIfRequired(fileCount);

        if (!adapter.execute()) {
            throw new BuildException(ERROR_RMIC_FAILED, getLocation());
        }

        moveGeneratedSources(adapter, fileCount);
    }
}

private void logCompileDetails(int fileCount) {
    log("RMI Compiling " + fileCount + " class" + (fileCount > 1 ? "es" : "") + " to " + getOutputDir(), Project.MSG_INFO);
}

private void listFilesIfRequired(int fileCount) {
    if (listFiles) {
        for (int i = 0; i < fileCount; i++) {
            log(compileList.get(i).toString());
        }
    }
}

private void moveGeneratedSources(RmicAdapter adapter, int fileCount) {
    if (sourceBase != null && !getOutputDir().equals(sourceBase) && fileCount > 0) {
        if (idl) {
            log("Cannot determine source files in IDL mode.", Project.MSG_WARN);
            log("sourcebase attribute will be ignored.", Project.MSG_WARN);
        } else {
            for (int i = 0; i < fileCount; i++) {
                moveGeneratedFile(getOutputDir(), sourceBase, (String) compileList.elementAt(i), adapter);
            }
        }
    }
}