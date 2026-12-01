public void execute() throws BuildException {
    try {
        compileList.clear();
        File outputDir = validateOutputDir();

        RmicAdapter adapter = getRmicAdapter();

        adapter.setRmic(this);

        loader = getProject().createClassLoader(adapter.getClasspath());

        if (classname == null) {
            scanBaseDirs(adapter);
        } else {
            scanSpecificClass(adapter);
        }

        int fileCount = compileList.size();
        if (fileCount > 0) {
            logCompile(fileCount, outputDir);
            executeCompiler(adapter, fileCount);
        }

        if (shouldMoveGeneratedFiles(fileCount)) {
            moveGeneratedFiles(fileCount, outputDir, adapter);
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

private RmicAdapter getRmicAdapter() {
    RmicAdapter adapter = nestedAdapter != null ? nestedAdapter :
            RmicAdapterFactory.getRmic(getCompiler(), this, createCompilerClasspath());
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

private void logCompile(int fileCount, File outputDir) {
    log("RMI Compiling " + fileCount + " class" + (fileCount > 1 ? "es" : "") + " to " + outputDir, Project.MSG_INFO);
    if (listFiles) {
        for (int i = 0; i < fileCount; i++) {
            log(compileList.get(i).toString());
        }
    }
}

private void executeCompiler(RmicAdapter adapter, int fileCount) throws BuildException {
    if (!adapter.execute()) {
        throw new BuildException(ERROR_RMIC_FAILED, getLocation());
    }
}

private boolean shouldMoveGeneratedFiles(int fileCount) {
    return null != sourceBase && !outputDir.equals(sourceBase) && fileCount > 0;
}

private void moveGeneratedFiles(int fileCount, File outputDir, RmicAdapter adapter) {
    if (idl) {
        log("Cannot determine sourcefiles in idl mode, ", Project.MSG_WARN);
        log("sourcebase attribute will be ignored.", Project.MSG_WARN);
    } else {
        for (int j = 0; j < fileCount; j++) {
            moveGeneratedFile(outputDir, sourceBase, (String) compileList.elementAt(j), adapter);
        }
    }
}