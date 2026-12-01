public void execute() throws BuildException {
    try {
        compileList.clear();

        File outputDir = validateOutputDir();

        RmicAdapter adapter = setupAdapter();

        if (classname == null) {
            scanBaseDirs(adapter);
        } else {
            scanSpecificClass(adapter);
        }

        compile(adapter, outputDir);

        if (shouldMoveGeneratedFiles()) {
            moveGeneratedFiles(adapter, outputDir);
        }
    } finally {
        cleanup();
    }
}

private File validateOutputDir() throws BuildException {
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
    return outputDir;
}

private RmicAdapter setupAdapter() {
    RmicAdapter adapter = nestedAdapter != null ? nestedAdapter : RmicAdapterFactory.getRmic(getCompiler(), this, createCompilerClasspath());
    adapter.setRmic(this);
    Path classpath = adapter.getClasspath();
    loader = getProject().createClassLoader(classpath);
    return adapter;
}

private void scanBaseDirs(RmicAdapter adapter) {
    DirectoryScanner ds = this.getDirectoryScanner(baseDir);
    String[] files = ds.getIncludedFiles();
    scanDir(baseDir, files, adapter.getMapper());
}

private void scanSpecificClass(RmicAdapter adapter) {
    String path = classname.replace('.', File.separatorChar) + ".class";
    File f = new File(baseDir, path);
    if (f.isFile()) {
        scanDir(baseDir, new String[]{path}, adapter.getMapper());
    } else {
        compileList.add(classname);
    }
}

private void compile(RmicAdapter adapter, File outputDir) throws BuildException {
    int fileCount = compileList.size();
    if (fileCount > 0) {
        logCompileMessage(fileCount, outputDir);
        if (!adapter.execute()) {
            throw new BuildException(ERROR_RMIC_FAILED, getLocation());
        }
    }
}

private void logCompileMessage(int fileCount, File outputDir) {
    log("RMI Compiling " + fileCount + " class" + (fileCount > 1 ? "es" : "") + " to " + outputDir, Project.MSG_INFO);
    if (listFiles) {
        for (int i = 0; i < compileList.size(); i++) {
            log(compileList.get(i).toString());
        }
    }
}

private boolean shouldMoveGeneratedFiles() {
    return null != sourceBase && !getOutputDir().equals(sourceBase) && compileList.size() > 0;
}

private void moveGeneratedFiles(RmicAdapter adapter, File outputDir) {
    if (idl) {
        log("Cannot determine sourcefiles in idl mode, ", Project.MSG_WARN);
        log("sourcebase attribute will be ignored.", Project.MSG_WARN);
    } else {
        for (int i = 0; i < compileList.size(); i++) {
            moveGeneratedFile(outputDir, sourceBase, (String) compileList.get(i), adapter);
        }
    }
}