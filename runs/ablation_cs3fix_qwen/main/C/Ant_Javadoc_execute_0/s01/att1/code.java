public void execute() throws BuildException {
    checkTaskName();
    
    // Initialize core data structures
    Vector packagesToDoc = new Vector();
    Path sourceDirs = initializeSourceDirs();
    
    // Validate and prepare documentation targets
    prepareDocumentationTargets(packagesToDoc, sourceDirs);
    
    // Setup command execution
    Commandline toExecute = setupCommandExecution();
    
    // Process javadoc arguments
    processJavadocArguments(toExecute, sourceDirs);
    
    // Handle external files and source/package names
    File tmpList = null;
    BufferedWriter srcListWriter = null;
    
    try {
        tmpList = handleExternalFiles(toExecute);
        srcListWriter = createSourceListWriter(tmpList);
        
        doSourceAndPackageNames(
            toExecute, packagesToDoc, getSourceFilesToDoc(),
            useExternalFile, tmpList, srcListWriter);
            
    } catch (IOException e) {
        cleanupTempFile(tmpList);
        throw new BuildException("Error creating temporary file", e, getLocation());
    } finally {
        FileUtils.close(srcListWriter);
    }
    
    // Add package list if specified
    if (packageList != null) {
        toExecute.createArgument().setValue("@" + packageList);
    }
    
    log(toExecute.describeCommand(), Project.MSG_VERBOSE);
    log("Javadoc execution", Project.MSG_INFO);
    
    // Execute the command
    executeJavadocCommand(toExecute, tmpList);
}

private Path initializeSourceDirs() {
    Path sourceDirs = new Path(getProject());
    if (sourcePath != null) {
        sourceDirs.addExisting(sourcePath);
    }
    return sourceDirs;
}

private void prepareDocumentationTargets(Vector packagesToDoc, Path sourceDirs) {
    checkPackageAndSourcePath();
    parsePackages(packagesToDoc, sourceDirs);
    checkPackages(packagesToDoc, sourceDirs);
    addSourceFiles(getSourceFilesToDoc());
    checkPackagesToDoc(packagesToDoc, getSourceFilesToDoc());
}

private Vector getSourceFilesToDoc() {
    return (Vector) sourceFiles.clone();
}

private Commandline setupCommandExecution() {
    Commandline toExecute = (Commandline) cmd.clone();
    if (executable != null) {
        toExecute.setExecutable(executable);
    } else {
        toExecute.setExecutable(JavaEnvUtils.getJdkExecutable("javadoc"));
    }
    return toExecute;
}

private void processJavadocArguments(Commandline toExecute, Path sourceDirs) {
    generalJavadocArguments(toExecute);
    doSourcePath(toExecute, sourceDirs);
    doDoclet(toExecute);
    doBootPath(toExecute);
    doLinks(toExecute);
    doGroup(toExecute);
    doGroups(toExecute);
    doDocFilesSubDirs(toExecute);
    doJava14(toExecute);
    
    if (breakiterator && (doclet == null || JAVADOC_5)) {
        toExecute.createArgument().setValue("-breakiterator");
    }
    
    if (useExternalFile) {
        writeExternalArgs(toExecute);
    }
}

private File handleExternalFiles(Commandline toExecute) throws IOException {
    if (useExternalFile) {
        File tmpList = FILE_UTILS.createTempFile("javadoc", "", null, true, true);
        toExecute.createArgument().setValue("@" + tmpList.getAbsolutePath());
        return tmpList;
    }
    return null;
}

private BufferedWriter createSourceListWriter(File tmpList) throws IOException {
    if (useExternalFile && tmpList != null) {
        return new BufferedWriter(new FileWriter(tmpList.getAbsolutePath(), true));
    }
    return null;
}

private void executeJavadocCommand(Commandline toExecute, File tmpList) throws BuildException {
    JavadocOutputStream out = new JavadocOutputStream(Project.MSG_INFO);
    JavadocOutputStream err = new JavadocOutputStream(Project.MSG_WARN);
    Execute exe = new Execute(new PumpStreamHandler(out, err));
    exe.setAntRun(getProject());
    exe.setWorkingDirectory(null);
    
    try {
        exe.setCommandline(toExecute.getCommandline());
        int ret = exe.execute();
        if (ret != 0 && failOnError) {
            throw new BuildException("Javadoc returned " + ret, getLocation());
        }
    } catch (IOException e) {
        throw new BuildException("Javadoc failed: " + e, e, getLocation());
    } finally {
        cleanupTempFile(tmpList);
        flushAndCloseStreams(out, err);
    }
}

private void cleanupTempFile(File tmpList) {
    if (tmpList != null) {
        tmpList.delete();
    }
}

private void flushAndCloseStreams(JavadocOutputStream out, JavadocOutputStream err) {
    out.logFlush();
    err.logFlush();
    try {
        out.close();
        err.close();
    } catch (IOException e) {
        // ignore
    }
}