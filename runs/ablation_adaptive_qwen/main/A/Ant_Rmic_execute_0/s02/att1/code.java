public void execute() throws BuildException {
    try {
        compileList.clear();
        validateOutputDir();
        
        RmicAdapter adapter = createRmicAdapter();
        adapter.setRmic(this);
        
        setupClassLoader(adapter);
        scanAndCompileClasses(adapter);
        moveGeneratedSourcesIfNeeded(adapter);
        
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
    if (verify) {
        log("Verify has been turned on.", Project.MSG_VERBOSE);
    }
}

private RmicAdapter createRmicAdapter() {
    return nestedAdapter != null ? nestedAdapter :
        RmicAdapterFactory.getRmic(getCompiler(), this, createCompilerClasspath());
}

private void setupClassLoader(RmicAdapter adapter) {
    Path classpath = adapter.getClasspath();
    loader = getProject().createClassLoader(classpath);
}

private void scanAndCompileClasses(RmicAdapter adapter) throws BuildException {
    if (classname == null) {
        scanAllClasses(adapter);
    } else {
        scanSpecificClass(adapter);
    }
    
    compileClassesIfFound(adapter);
}

private void scanAllClasses(RmicAdapter adapter) {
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
        // Does not exist, so checking whether it is up to date makes no sense.
        // Compilation will fail later anyway, but tests expect a certain output.
        compileList.add(classname);
    }
}

private void compileClassesIfFound(RmicAdapter adapter) throws BuildException {
    int fileCount = compileList.size();
    if (fileCount > 0) {
        logCompilationInfo(fileCount);
        listFilesIfEnabled(fileCount);
        
        if (!adapter.execute()) {
            throw new BuildException(ERROR_RMIC_FAILED, getLocation());
        }
    }
}

private void logCompilationInfo(int fileCount) {
    File outputDir = getOutputDir();
    log("RMI Compiling " + fileCount + " class" + (fileCount > 1 ? "es" : "") + 
        " to " + outputDir, Project.MSG_INFO);
}

private void listFilesIfEnabled(int fileCount) {
    if (listFiles) {
        for (int i = 0; i < fileCount; i++) {
            log(compileList.get(i).toString());
        }
    }
}

private void moveGeneratedSourcesIfNeeded(RmicAdapter adapter) throws BuildException {
    File outputDir = getOutputDir();
    int fileCount = compileList.size();
    
    if (null != sourceBase && !outputDir.equals(sourceBase) && fileCount > 0) {
        if (idl) {
            logWarningsForIdlMode();
        } else {
            moveGeneratedFiles(adapter, fileCount);
        }
    }
}

private void logWarningsForIdlMode() {
    log("Cannot determine sourcefiles in idl mode, ", Project.MSG_WARN);
    log("sourcebase attribute will be ignored.", Project.MSG_WARN);
}

private void moveGeneratedFiles(RmicAdapter adapter, int fileCount) throws BuildException {
    for (int j = 0; j < fileCount; j++) {
        moveGeneratedFile(outputDir, sourceBase, 
                         (String) compileList.elementAt(j), adapter);
    }
}