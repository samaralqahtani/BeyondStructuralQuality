public void execute() throws BuildException {
    try {
        compileList.clear();
        validateOutputDir();
        prepareAdapterAndLoader();
        
        if (classname == null) {
            scanAllFiles();
        } else {
            scanSpecificClass();
        }
        
        processCompilation();
        moveGeneratedSources();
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

private void prepareAdapterAndLoader() throws BuildException {
    if (verify) {
        log("Verify has been turned on.", Project.MSG_VERBOSE);
    }
    
    RmicAdapter adapter = nestedAdapter != null ? nestedAdapter :
        RmicAdapterFactory.getRmic(getCompiler(), this, createCompilerClasspath());
    adapter.setRmic(this);
    
    Path classpath = adapter.getClasspath();
    loader = getProject().createClassLoader(classpath);
}

private void scanAllFiles() throws BuildException {
    DirectoryScanner ds = this.getDirectoryScanner(baseDir);
    String[] files = ds.getIncludedFiles();
    RmicAdapter adapter = getAdapter();
    scanDir(baseDir, files, adapter.getMapper());
}

private void scanSpecificClass() {
    String path = classname.replace('.', File.separatorChar) + ".class";
    File f = new File(baseDir, path);
    if (f.isFile()) {
        RmicAdapter adapter = getAdapter();
        scanDir(baseDir, new String[]{path}, adapter.getMapper());
    } else {
        // Does not exist, so checking whether it is up to date makes no sense
        compileList.add(classname);
    }
}

private RmicAdapter getAdapter() throws BuildException {
    return nestedAdapter != null ? nestedAdapter :
        RmicAdapterFactory.getRmic(getCompiler(), this, createCompilerClasspath());
}

private void processCompilation() throws BuildException {
    int fileCount = compileList.size();
    if (fileCount > 0) {
        log("RMI Compiling " + fileCount + " class" + (fileCount > 1 ? "es" : "") 
            + " to " + getOutputDir(), Project.MSG_INFO);

        if (listFiles) {
            for (int i = 0; i < fileCount; i++) {
                log(compileList.get(i).toString());
            }
        }

        RmicAdapter adapter = getAdapter();
        if (!adapter.execute()) {
            throw new BuildException(ERROR_RMIC_FAILED, getLocation());
        }
    }
}

private void moveGeneratedSources() throws BuildException {
    int fileCount = compileList.size();
    if (null != sourceBase && !getOutputDir().equals(sourceBase) && fileCount > 0) {
        if (idl) {
            log("Cannot determine sourcefiles in idl mode, ", Project.MSG_WARN);
            log("sourcebase attribute will be ignored.", Project.MSG_WARN);
        } else {
            RmicAdapter adapter = getAdapter();
            for (int j = 0; j < fileCount; j++) {
                moveGeneratedFile(getOutputDir(), sourceBase,
                                (String) compileList.elementAt(j), adapter);
            }
        }
    }
}