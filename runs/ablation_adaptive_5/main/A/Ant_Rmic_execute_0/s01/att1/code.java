public void execute() throws BuildException {
    try {
        compileList.clear();

        File outputDir = getOutputDir();
        validateOutputDirectory(outputDir);
        logVerificationStatus();

        RmicAdapter adapter = createRmicAdapter();
        configureAdapter(adapter);
        buildCompileList(adapter);

        int fileCount = compileList.size();
        compileClasses(adapter, outputDir, fileCount);
        moveGeneratedSources(adapter, outputDir, fileCount);
    } finally {
        cleanup();
    }
}

private void validateOutputDirectory(File outputDir) {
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

private void logVerificationStatus() {
    if (verify) {
        log("Verify has been turned on.", Project.MSG_VERBOSE);
    }
}

private RmicAdapter createRmicAdapter() {
    if (nestedAdapter != null) {
        return nestedAdapter;
    }
    return RmicAdapterFactory.getRmic(
        getCompiler(),
        this,
        createCompilerClasspath()
    );
}

private void configureAdapter(RmicAdapter adapter) {
    adapter.setRmic(this);

    Path classpath = adapter.getClasspath();
    loader = getProject().createClassLoader(classpath);
}

private void buildCompileList(RmicAdapter adapter) {
    if (classname == null) {
        scanIncludedClasses(adapter);
    } else {
        scanSpecifiedClass(adapter);
    }
}

private void scanIncludedClasses(RmicAdapter adapter) {
    DirectoryScanner scanner = getDirectoryScanner(baseDir);
    scanDir(baseDir, scanner.getIncludedFiles(), adapter.getMapper());
}

private void scanSpecifiedClass(RmicAdapter adapter) {
    String classFilePath = classname.replace('.', File.separatorChar) + ".class";
    File classFile = new File(baseDir, classFilePath);

    if (classFile.isFile()) {
        scanDir(
            baseDir,
            new String[] {classFilePath},
            adapter.getMapper()
        );
    } else {
        compileList.add(classname);
    }
}

private void compileClasses(
    RmicAdapter adapter,
    File outputDir,
    int fileCount
) {
    if (fileCount == 0) {
        return;
    }

    logCompilation(fileCount, outputDir);
    logFiles(fileCount);

    if (!adapter.execute()) {
        throw new BuildException(ERROR_RMIC_FAILED, getLocation());
    }
}

private void logCompilation(int fileCount, File outputDir) {
    String classLabel = fileCount == 1 ? " class" : " classes";
    log(
        "RMI Compiling " + fileCount + classLabel + " to " + outputDir,
        Project.MSG_INFO
    );
}

private void logFiles(int fileCount) {
    if (!listFiles) {
        return;
    }

    for (int i = 0; i < fileCount; i++) {
        log(compileList.get(i).toString());
    }
}

private void moveGeneratedSources(
    RmicAdapter adapter,
    File outputDir,
    int fileCount
) {
    if (fileCount == 0
        || sourceBase == null
        || outputDir.equals(sourceBase)) {
        return;
    }

    if (idl) {
        log("Cannot determine sourcefiles in idl mode, ", Project.MSG_WARN);
        log("sourcebase attribute will be ignored.", Project.MSG_WARN);
        return;
    }

    for (int i = 0; i < fileCount; i++) {
        moveGeneratedFile(
            outputDir,
            sourceBase,
            (String) compileList.elementAt(i),
            adapter
        );
    }
}