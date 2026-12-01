public void execute() throws BuildException {
    try {
        compileList.clear();
        File outputDir = validateOutputDir();
        
        handleVerificationLogging();
        
        RmicAdapter adapter = createRmicAdapter();
        adapter.setRmic(this);
        
        setupClassLoader(adapter);
        
        processCompilationFiles(adapter);
        
        int fileCount = compileList.size();
        if (fileCount > 0) {
            logCompilationInfo(outputDir, fileCount);
            
            if (listFiles) {
                logCompileList(fileCount);
            }
            
            executeCompilation(adapter);
            moveGeneratedSources(outputDir, fileCount, adapter);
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

private void handleVerificationLogging() {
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

private void processCompilationFiles(RmicAdapter adapter) throws BuildException {
    if (classname == null) {
        DirectoryScanner ds = this.getDirectoryScanner(baseDir);
        String[] files = ds.getIncludedFiles();
        scanDir(baseDir, files, adapter.getMapper());
    } else {
        processSpecificClass(adapter);
    }
}

private void processSpecificClass(RmicAdapter adapter) {
    String path = classname.replace('.', File.separatorChar) + ".class";
    File f = new File(baseDir, path);
    if (f.isFile()) {
        scanDir(baseDir, new String[]{path}, adapter.getMapper());
    } else {
        // Does not exist, so checking whether it is up to
        // date makes no sense.  Compilation will fail
        // later anyway, but tests expect a certain output.
        compileList.add(classname);
    }
}

private void logCompilationInfo(File outputDir, int fileCount) {
    log("RMI Compiling " + fileCount + " class" + 
        (fileCount > 1 ? "es" : "") + " to " + outputDir, Project.MSG_INFO);
}

private void logCompileList(int fileCount) {
    for (int i = 0; i < fileCount; i++) {
        log(compileList.get(i).toString());
    }
}

private void executeCompilation(RmicAdapter adapter) throws BuildException {
    if (!adapter.execute()) {
        throw new BuildException(ERROR_RMIC_FAILED, getLocation());
    }
}

private void moveGeneratedSources(File outputDir, int fileCount, RmicAdapter adapter) {
    if (null != sourceBase && !outputDir.equals(sourceBase) && fileCount > 0) {
        if (idl) {
            log("Cannot determine sourcefiles in idl mode, ", Project.MSG_WARN);
            log("sourcebase attribute will be ignored.", Project.MSG_WARN);
        } else {
            for (int j = 0; j < fileCount; j++) {
                moveGeneratedFile(outputDir, sourceBase,
                    (String) compileList.elementAt(j), adapter);
            }
        }
    }
}