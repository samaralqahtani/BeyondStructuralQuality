public void execute() throws BuildException {
    try {
        validateOutputDir();
        initializeCompileList();

        RmicAdapter adapter = getRmicAdapter();
        adapter.setRmic(this);

        setupClassLoader(adapter);

        if (classname == null) {
            scanBaseDir(adapter);
        } else {
            processClassname(adapter);
        }

        int fileCount = compileList.size();
        if (fileCount > 0) {
            logCompileDetails(fileCount);
            executeCompilation(adapter, fileCount);
            moveGeneratedSources(adapter, fileCount);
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

private void initializeCompileList() {
    compileList.clear();
    if (verify) {
        log("Verify has been turned on.", Project.MSG_VERBOSE);
    }
}

private RmicAdapter getRmicAdapter() {
    return nestedAdapter != null ? nestedAdapter :
        RmicAdapterFactory.getRmic(getCompiler(), this, createCompilerClasspath());
}

private void setupClassLoader(RmicAdapter adapter) {
    Path classpath = adapter.getClasspath();
    loader = getProject().createClassLoader(classpath);
}

private void scanBaseDir(RmicAdapter adapter) {
    DirectoryScanner ds = getDirectoryScanner(baseDir);
    String[] files = ds.getIncludedFiles();
    scanDir(baseDir, files, adapter.getMapper());
}

private void processClassname(RmicAdapter adapter) {
    String path = classname.replace('.', File.separatorChar) + ".class";
    File classFile = new File(baseDir, path);
    if (classFile.isFile()) {
        scanDir(baseDir, new String[]{path}, adapter.getMapper());
    } else {
        compileList.add(classname);
    }
}

private void logCompileDetails(int fileCount) {
    log("RMI Compiling " + fileCount + " class" + (fileCount > 1 ? "es" : "") +
        " to " + getOutputDir(), Project.MSG_INFO);

    if (listFiles) {
        for (Object file : compileList) {
            log(file.toString());
        }
    }
}

private void executeCompilation(RmicAdapter adapter, int fileCount) throws BuildException {
    if (!adapter.execute()) {
        throw new BuildException(ERROR_RMIC_FAILED, getLocation());
    }
}

private void moveGeneratedSources(RmicAdapter adapter, int fileCount) {
    if (sourceBase != null && !getOutputDir().equals(sourceBase) && fileCount > 0) {
        if (idl) {
            log("Cannot determine source files in IDL mode.", Project.MSG_WARN);
            log("sourcebase attribute will be ignored.", Project.MSG_WARN);
        } else {
            for (Object file : compileList) {
                moveGeneratedFile(getOutputDir(), sourceBase, (String) file, adapter);
            }
        }
    }
}