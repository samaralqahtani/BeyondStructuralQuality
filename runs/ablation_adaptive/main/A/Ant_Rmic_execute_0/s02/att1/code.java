public void execute() throws BuildException {
    try {
        validateOutputDir();
        RmicAdapter adapter = setupAdapter();
        setupClassLoader(adapter);
        processClassFiles(adapter);
        compileClassFiles(adapter);
        moveGeneratedFiles();
    } finally {
        cleanup();
    }
}

private void validateOutputDir() throws BuildException {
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

private RmicAdapter setupAdapter() {
    RmicAdapter adapter = nestedAdapter != null ? nestedAdapter :
            RmicAdapterFactory.getRmic(getCompiler(), this, createCompilerClasspath());
    adapter.setRmic(this);
    return adapter;
}

private void setupClassLoader(RmicAdapter adapter) {
    Path classpath = adapter.getClasspath();
    loader = getProject().createClassLoader(classpath);
}

private void processClassFiles(RmicAdapter adapter) {
    if (classname == null) {
        DirectoryScanner ds = this.getDirectoryScanner(baseDir);
        String[] files = ds.getIncludedFiles();
        scanDir(baseDir, files, adapter.getMapper());
    } else {
        processSpecificClassFile(adapter);
    }
}

private void processSpecificClassFile(RmicAdapter adapter) {
    String path = classname.replace('.', File.separatorChar) + ".class";
    File f = new File(baseDir, path);
    if (f.isFile()) {
        scanDir(baseDir, new String[]{path}, adapter.getMapper());
    } else {
        compileList.add(classname);
    }
}

private void compileClassFiles(RmicAdapter adapter) throws BuildException {
    int fileCount = compileList.size();
    if (fileCount > 0) {
        logCompileInfo(fileCount);
        if (!adapter.execute()) {
            throw new BuildException(ERROR_RMIC_FAILED, getLocation());
        }
    }
}

private void logCompileInfo(int fileCount) {
    log("RMI Compiling " + fileCount + " class" + (fileCount > 1 ? "es" : "") + " to " + outputDir, Project.MSG_INFO);
    if (listFiles) {
        for (int i = 0; i < fileCount; i++) {
            log(compileList.get(i).toString());
        }
    }
}

private void moveGeneratedFiles() {
    int fileCount = compileList.size();
    if (null != sourceBase && !outputDir.equals(sourceBase) && fileCount > 0) {
        if (idl) {
            log("Cannot determine sourcefiles in idl mode, ", Project.MSG_WARN);
            log("sourcebase attribute will be ignored.", Project.MSG_WARN);
        } else {
            for (int j = 0; j < fileCount; j++) {
                moveGeneratedFile(outputDir, sourceBase, (String) compileList.elementAt(j), adapter);
            }
        }
    }
}