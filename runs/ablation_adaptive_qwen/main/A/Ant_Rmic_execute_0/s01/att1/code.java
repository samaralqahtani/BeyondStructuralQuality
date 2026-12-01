public void execute() throws BuildException {
    try {
        compileList.clear();
        File outputDir = prepareExecution();
        RmicAdapter adapter = createRmicAdapter();
        
        populateCompileList(adapter);
        
        int fileCount = compileList.size();
        if (fileCount > 0) {
            executeCompilation(adapter, outputDir, fileCount);
            moveGeneratedSourcesIfNeeded(outputDir, fileCount, adapter);
        }
    } finally {
        cleanup();
    }
}

private File prepareExecution() throws BuildException {
    File outputDir = getOutputDir();
    validateOutputDir(outputDir);
    
    if (verify) {
        log("Verify has been turned on.", Project.MSG_VERBOSE);
    }
    
    return outputDir;
}

private void validateOutputDir(File outputDir) throws BuildException {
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

private RmicAdapter createRmicAdapter() {
    RmicAdapter adapter = nestedAdapter != null ? nestedAdapter :
        RmicAdapterFactory.getRmic(getCompiler(), this, createCompilerClasspath());
    adapter.setRmic(this);
    
    Path classpath = adapter.getClasspath();
    loader = getProject().createClassLoader(classpath);
    
    return adapter;
}

private void populateCompileList(RmicAdapter adapter) {
    if (classname == null) {
        scanAllClasses(adapter);
    } else {
        scanSpecificClass(adapter);
    }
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
        scanDir(baseDir, new String[] {path}, adapter.getMapper());
    } else {
        // Does not exist, so checking whether it is up to
        // date makes no sense.  Compilation will fail
        // later anyway, but tests expect a certain output.
        compileList.add(classname);
    }
}

private void executeCompilation(RmicAdapter adapter, File outputDir, int fileCount) throws BuildException {
    log("RMI Compiling " + fileCount + " class" + (fileCount > 1 ? "es" : "") + " to " + outputDir, Project.MSG_INFO);

    if (listFiles) {
        for (int i = 0; i < fileCount; i++) {
            log(compileList.get(i).toString());
        }
    }

    if (!adapter.execute()) {
        throw new BuildException(ERROR_RMIC_FAILED, getLocation());
    }
}

private void moveGeneratedSourcesIfNeeded(File outputDir, int fileCount, RmicAdapter adapter) {
    if (null != sourceBase && !outputDir.equals(sourceBase) && fileCount > 0) {
        if (idl) {
            log("Cannot determine sourcefiles in idl mode, ", Project.MSG_WARN);
            log("sourcebase attribute will be ignored.", Project.MSG_WARN);
        } else {
            moveGeneratedFiles(outputDir, sourceBase, adapter, fileCount);
        }
    }
}

private void moveGeneratedFiles(File outputDir, File sourceBase, RmicAdapter adapter, int fileCount) {
    for (int j = 0; j < fileCount; j++) {
        moveGeneratedFile(outputDir, sourceBase, (String) compileList.elementAt(j), adapter);
    }
}