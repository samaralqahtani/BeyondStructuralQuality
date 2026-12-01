public void execute() throws BuildException {
    try {
        compileList.clear();
        File outputDir = validateOutputDir();
        RmicAdapter adapter = setupAdapter();

        if (classname == null) {
            processFilesFromBaseDir(adapter);
        } else {
            processSpecificClass(adapter);
        }

        int fileCount = compileList.size();
        if (fileCount > 0) {
            logCompilationDetails(outputDir, fileCount);
            executeCompilation(adapter);
        }

        if (null != sourceBase && !outputDir.equals(sourceBase) && fileCount > 0) {
            handleGeneratedFiles(outputDir, fileCount, adapter);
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

private void processFilesFromBaseDir(RmicAdapter adapter) {
    DirectoryScanner ds = this.getDirectoryScanner(baseDir);
    String[] files = ds.getIncludedFiles();
    scanDir(baseDir, files, adapter.getMapper());
}

private void processSpecificClass(RmicAdapter adapter) {
    String path = classname.replace('.', File.separatorChar) + ".class";
    File f = new File(baseDir, path);
    if (f.isFile()) {
        scanDir(baseDir, new String[]{path}, adapter.getMapper());
    } else {
        compileList.add(classname);
    }
}

private void logCompilationDetails(File outputDir, int fileCount) {
    log("RMI Compiling " + fileCount + " class" + (fileCount > 1 ? "es" : "") + " to " + outputDir, Project.MSG_INFO);
    if (listFiles) {
        for (int i = 0; i < fileCount; i++) {
            log(compileList.get(i).toString());
        }
    }
}

private void executeCompilation(RmicAdapter adapter) throws BuildException {
    if (!adapter.execute()) {
        throw new BuildException(ERROR_RMIC_FAILED, getLocation());
    }
}

private void handleGeneratedFiles(File outputDir, int fileCount, RmicAdapter adapter) {
    if (idl) {
        log("Cannot determine sourcefiles in idl mode, ", Project.MSG_WARN);
        log("sourcebase attribute will be ignored.", Project.MSG_WARN);
    } else {
        for (int j = 0; j < fileCount; j++) {
            moveGeneratedFile(outputDir, sourceBase, (String) compileList.elementAt(j), adapter);
        }
    }
}