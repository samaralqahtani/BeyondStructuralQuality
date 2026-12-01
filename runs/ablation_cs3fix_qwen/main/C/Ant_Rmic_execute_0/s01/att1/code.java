public void execute() throws BuildException {
    try {
        compileList.clear();
        
        validateOutputDir();
        
        if (verify) {
            log("Verify has been turned on.", Project.MSG_VERBOSE);
        }
        
        RmicAdapter adapter = createRmicAdapter();
        adapter.setRmic(this);
        
        Path classpath = adapter.getClasspath();
        loader = getProject().createClassLoader(classpath);
        
        populateCompileList(adapter);
        
        processCompilation(adapter);
        
        handleGeneratedSources(adapter);
        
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

private RmicAdapter createRmicAdapter() {
    return nestedAdapter != null ? nestedAdapter :
           RmicAdapterFactory.getRmic(getCompiler(), this, createCompilerClasspath());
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
        // later anyway, but tests expect a certain
        // output.
        compileList.add(classname);
    }
}

private void processCompilation(RmicAdapter adapter) throws BuildException {
    int fileCount = compileList.size();
    if (fileCount > 0) {
        log("RMI Compiling " + fileCount + " class" 
            + (fileCount > 1 ? "es" : "") + " to " 
            + getOutputDir(), Project.MSG_INFO);

        if (listFiles) {
            for (int i = 0; i < fileCount; i++) {
                log(compileList.get(i).toString());
            }
        }

        // finally, lets execute the compiler!!
        if (!adapter.execute()) {
            throw new BuildException(ERROR_RMIC_FAILED, getLocation());
        }
    }
}

private void handleGeneratedSources(RmicAdapter adapter) throws BuildException {
    int fileCount = compileList.size();
    File outputDir = getOutputDir();
    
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