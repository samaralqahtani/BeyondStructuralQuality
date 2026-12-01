public void execute() throws BuildException {
    try {
        compileList.clear();
        validateOutputDir();
        logVerifyOption();

        RmicAdapter adapter = initializeRmicAdapter();
        adapter.setRmic(this);

        Path classpath = adapter.getClasspath();
        loader = getProject().createClassLoader(classpath);

        if (classname == null) {
            scanBaseDirectory(adapter);
        } else {
            processSingleClass(adapter);
        }

        int fileCount = compileList.size();
        if (fileCount > 0) {
            logCompilationDetails(fileCount);
            executeCompilation(adapter);
            moveGeneratedSources(fileCount, adapter);
        }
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

private void logVerifyOption() {
    if (verify) {
        log("Verify has been turned on.", Project.MSG_VERBOSE);
    }
}

private RmicAdapter initializeRmicAdapter() throws BuildException {
    return nestedAdapter != null ? nestedAdapter :
           RmicAdapterFactory.getRmic(getCompiler(), this, createCompilerClasspath());
}

private void scanBaseDirectory(RmicAdapter adapter) {
    DirectoryScanner ds = this.getDirectoryScanner(baseDir);
    String[] files = ds.getIncludedFiles();
    scanDir(baseDir, files, adapter.getMapper());
}

private void processSingleClass(RmicAdapter adapter) {
    String path = classname.replace('.', File.separatorChar) + ".class";
    File classFile = new File(baseDir, path);
    if (classFile.isFile()) {
        scanDir(baseDir, new String[]{path}, adapter.getMapper());
    } else {
        compileList.add(classname);
    }
}

private void logCompilationDetails(int fileCount) {
    log("RMI Compiling " + fileCount + " class" + (fileCount > 1 ? "es" : "") +
        " to " + getOutputDir(), Project.MSG_INFO);

    if (listFiles) {
        for (Object file : compileList) {
            log(file.toString());
        }
    }
}

private void executeCompilation(RmicAdapter adapter) throws BuildException {
    if (!adapter.execute()) {
        throw new BuildException(ERROR_RMIC_FAILED, getLocation());
    }
}

private void moveGeneratedSources(int fileCount, RmicAdapter adapter) {
    if (sourceBase != null && !getOutputDir().equals(sourceBase) && fileCount > 0) {
        if (idl) {
            log("Cannot determine sourcefiles in idl mode, ", Project.MSG_WARN);
            log("sourcebase attribute will be ignored.", Project.MSG_WARN);
        } else {
            for (Object file : compileList) {
                moveGeneratedFile(getOutputDir(), sourceBase, (String) file, adapter);
            }
        }
    }
}