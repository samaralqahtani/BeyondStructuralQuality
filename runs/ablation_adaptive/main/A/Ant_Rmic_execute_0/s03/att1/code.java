public void execute() throws BuildException {
    try {
        validateOutputDir();
        RmicAdapter adapter = getRmicAdapter();
        adapter.setRmic(this);
        loader = getProject().createClassLoader(adapter.getClasspath());
        compileClasses(adapter);
        moveGeneratedFiles(adapter);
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

private RmicAdapter getRmicAdapter() {
    return nestedAdapter != null ? nestedAdapter :
            RmicAdapterFactory.getRmic(getCompiler(), this, createCompilerClasspath());
}

private void compileClasses(RmicAdapter adapter) throws BuildException {
    if (classname == null) {
        compileFromDirectory(adapter);
    } else {
        compileFromClassname(adapter);
    }
    logCompilation(adapter);
    if (!adapter.execute()) {
        throw new BuildException(ERROR_RMIC_FAILED, getLocation());
    }
}

private void compileFromDirectory(RmicAdapter adapter) {
    DirectoryScanner ds = this.getDirectoryScanner(baseDir);
    String[] files = ds.getIncludedFiles();
    scanDir(baseDir, files, adapter.getMapper());
}

private void compileFromClassname(RmicAdapter adapter) {
    String path = classname.replace('.', File.separatorChar) + ".class";
    File f = new File(baseDir, path);
    if (f.isFile()) {
        scanDir(baseDir, new String[]{path}, adapter.getMapper());
    } else {
        compileList.add(classname);
    }
}

private void logCompilation(RmicAdapter adapter) {
    int fileCount = compileList.size();
    if (fileCount > 0) {
        log("RMI Compiling " + fileCount + " class" + (fileCount > 1 ? "es" : "") + " to " + getOutputDir(), Project.MSG_INFO);
        if (listFiles) {
            compileList.forEach(file -> log(file.toString()));
        }
    }
}

private void moveGeneratedFiles(RmicAdapter adapter) {
    File outputDir = getOutputDir();
    if (sourceBase != null && !outputDir.equals(sourceBase) && compileList.size() > 0) {
        if (idl) {
            log("Cannot determine sourcefiles in idl mode, ", Project.MSG_WARN);
            log("sourcebase attribute will be ignored.", Project.MSG_WARN);
        } else {
            compileList.forEach(file -> moveGeneratedFile(outputDir, sourceBase, file, adapter));
        }
    }
}