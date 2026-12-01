public void execute() throws BuildException {
    try {
        compileList.clear();

        File outputDir = validateOutputDirectory();
        RmicAdapter adapter = createRmicAdapter();

        configureAdapter(adapter);
        buildCompileList(adapter);
        compile(outputDir, adapter);
        moveGeneratedSources(outputDir, adapter);
    } finally {
        cleanup();
    }
}

private File validateOutputDirectory() {
    File outputDir = getOutputDir();

    if (outputDir == null) {
        throw new BuildException(ERROR_BASE_NOT_SET, getLocation());
    }
    if (!outputDir.exists()) {
        throw new BuildException(ERROR_NO_BASE_EXISTS + outputDir,
                                 getLocation());
    }
    if (!outputDir.isDirectory()) {
        throw new BuildException(ERROR_NOT_A_DIR + outputDir, getLocation());
    }

    if (verify) {
        log("Verify has been turned on.", Project.MSG_VERBOSE);
    }

    return outputDir;
}

private RmicAdapter createRmicAdapter() {
    if (nestedAdapter != null) {
        return nestedAdapter;
    }

    return RmicAdapterFactory.getRmic(getCompiler(), this,
                                      createCompilerClasspath());
}

private void configureAdapter(RmicAdapter adapter) {
    adapter.setRmic(this);

    Path classpath = adapter.getClasspath();
    loader = getProject().createClassLoader(classpath);
}

private void buildCompileList(RmicAdapter adapter) {
    if (classname == null) {
        scanBaseDirectory(adapter);
    } else {
        scanClassname(adapter);
    }
}

private void scanBaseDirectory(RmicAdapter adapter) {
    DirectoryScanner scanner = getDirectoryScanner(baseDir);
    scanDir(baseDir, scanner.getIncludedFiles(), adapter.getMapper());
}

private void scanClassname(RmicAdapter adapter) {
    String path = classname.replace('.', File.separatorChar) + ".class";
    File classFile = new File(baseDir, path);

    if (classFile.isFile()) {
        scanDir(baseDir, new String[] {path}, adapter.getMapper());
    } else {
        compileList.add(classname);
    }
}

private void compile(File outputDir, RmicAdapter adapter) {
    int fileCount = compileList.size();
    if (fileCount == 0) {
        return;
    }

    logCompilationSummary(outputDir, fileCount);
    logFiles(fileCount);

    if (!adapter.execute()) {
        throw new BuildException(ERROR_RMIC_FAILED, getLocation());
    }
}

private void logCompilationSummary(File outputDir, int fileCount) {
    String suffix = fileCount > 1 ? "es" : "";
    log("RMI Compiling " + fileCount + " class" + suffix + " to "
        + outputDir, Project.MSG_INFO);
}

private void logFiles(int fileCount) {
    if (!listFiles) {
        return;
    }

    for (int i = 0; i < fileCount; i++) {
        log(compileList.get(i).toString());
    }
}

private void moveGeneratedSources(File outputDir, RmicAdapter adapter) {
    if (sourceBase == null || outputDir.equals(sourceBase)
        || compileList.size() == 0) {
        return;
    }

    if (idl) {
        log("Cannot determine sourcefiles in idl mode, ", Project.MSG_WARN);
        log("sourcebase attribute will be ignored.", Project.MSG_WARN);
        return;
    }

    for (int i = 0; i < compileList.size(); i++) {
        moveGeneratedFile(outputDir, sourceBase,
                          (String) compileList.elementAt(i), adapter);
    }
}