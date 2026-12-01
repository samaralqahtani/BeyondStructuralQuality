public void execute() throws BuildException {
    try {
        compileList.clear();
        
        File outputDir = getOutputDir();
        validateOutputDir(outputDir);
        
        if (verify) {
            log("Verify has been turned on.", Project.MSG_VERBOSE);
        }
        
        RmicAdapter adapter = createAdapter();
        adapter.setRmic(this);
        
        setupClassLoader(adapter);
        populateCompileList(adapter);
        
        int fileCount = compileList.size();
        if (fileCount > 0) {
            logCompilationInfo(fileCount, outputDir);
            
            if (listFiles) {
                listFilesToCompile(fileCount);
            }
            
            executeCompilation(adapter);
            handleGeneratedSources(outputDir, fileCount, adapter);
        }
    } finally {
        cleanup();
    }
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

private RmicAdapter createAdapter() {
    return nestedAdapter != null ? nestedAdapter :
           RmicAdapterFactory.getRmic(getCompiler(), this, createCompilerClasspath());
}

private void setupClassLoader(RmicAdapter adapter) {
    Path classpath = adapter.getClasspath();
    loader = getProject().createClassLoader(classpath);
}

private void populateCompileList(RmicAdapter adapter) {
    if (classname == null) {
        populateFromDirectoryScanner(adapter);
    } else {
        populateFromClassname(adapter);
    }
}

private void populateFromDirectoryScanner(RmicAdapter adapter) {
    DirectoryScanner ds = this.getDirectoryScanner(baseDir);
    String[] files = ds.getIncludedFiles();
    scanDir(baseDir, files, adapter.getMapper());
}

private void populateFromClassname(RmicAdapter adapter) {
    String path = classname.replace('.', File.separatorChar) + ".class";
    File f = new File(baseDir, path);
    if (f.isFile()) {
        scanDir(baseDir, new String[] {path}, adapter.getMapper());
    } else {
        // Does not exist, so checking whether it is up to date makes no sense
        compileList.add(classname);
    }
}

private void logCompilationInfo(int fileCount, File outputDir) {
    log("RMI Compiling " + fileCount + " class" + (fileCount > 1 ? "es" : "") + 
        " to " + outputDir, Project.MSG_INFO);
}

private void listFilesToCompile(int fileCount) {
    for (int i = 0; i < fileCount; i++) {
        log(compileList.get(i).toString());
    }
}

private void executeCompilation(RmicAdapter adapter) throws BuildException {
    if (!adapter.execute()) {
        throw new BuildException(ERROR_RMIC_FAILED, getLocation());
    }
}

private void handleGeneratedSources(File outputDir, int fileCount, RmicAdapter adapter) {
    if (null != sourceBase && !outputDir.equals(sourceBase) && fileCount > 0) {
        if (idl) {
            log("Cannot determine sourcefiles in idl mode, ", Project.MSG_WARN);
            log("sourcebase attribute will be ignored.", Project.MSG_WARN);
        } else {
            moveGeneratedFiles(outputDir, fileCount, adapter);
        }
    }
}

private void moveGeneratedFiles(File outputDir, int fileCount, RmicAdapter adapter) {
    for (int j = 0; j < fileCount; j++) {
        moveGeneratedFile(outputDir, sourceBase, (String) compileList.elementAt(j), adapter);
    }
}