public void execute() throws BuildException {
    checkTaskName();
    
    // Initialize core data structures
    Vector packagesToDoc = new Vector();
    Path sourceDirs = initializeSourcePaths();
    
    // Process packages and source files
    processPackagesAndSources(packagesToDoc, sourceDirs);
    
    // Setup and execute javadoc command
    executeJavadocCommand(packagesToDoc, sourceDirs);
}

private Path initializeSourcePaths() {
    checkPackageAndSourcePath();
    Path sourceDirs = new Path(getProject());
    if (sourcePath != null) {
        sourceDirs.addExisting(sourcePath);
    }
    return sourceDirs;
}

private void processPackagesAndSources(Vector packagesToDoc, Path sourceDirs) {
    parsePackages(packagesToDoc, sourceDirs);
    checkPackages(packagesToDoc, sourceDirs);
    
    Vector sourceFilesToDoc = (Vector) sourceFiles.clone();
    addSourceFiles(sourceFilesToDoc);
    checkPackagesToDoc(packagesToDoc, sourceFilesToDoc);
}

private void executeJavadocCommand(Vector packagesToDoc, Path sourceDirs) throws BuildException {
    log("Generating Javadoc", Project.MSG_INFO);
    
    Commandline toExecute = prepareCommandline(sourceDirs);
    File tmpList = null;
    BufferedWriter srcListWriter = null;
    
    try {
        // Handle external file usage
        if (useExternalFile) {
            tmpList = setupExternalFile(toExecute);
            srcListWriter = new BufferedWriter(new FileWriter(tmpList.getAbsolutePath(), true));
        }
        
        doSourceAndPackageNames(toExecute, packagesToDoc, getSourceFilesToDoc(), 
                               useExternalFile, tmpList, srcListWriter);
                               
        if (packageList != null) {
            toExecute.createArgument().setValue("@" + packageList);
        }
        
        logAndExecuteCommand(toExecute, tmpList);
        
    } catch (IOException e) {
        cleanupTemporaryFile(tmpList);
        throw new BuildException("Error creating temporary file", e, getLocation());
    } finally {
        FileUtils.close(srcListWriter);
    }
}

private Commandline prepareCommandline(Path sourceDirs) {
    Commandline toExecute = (Commandline) cmd.clone();
    setupExecutable(toExecute);
    
    // Add all javadoc arguments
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
    
    return toExecute;
}

private void setupExecutable(Commandline toExecute) {
    if (executable != null) {
        toExecute.setExecutable(executable);
    } else {
        toExecute.setExecutable(JavaEnvUtils.getJdkExecutable("javadoc"));
    }
}

private File setupExternalFile(Commandline toExecute) throws IOException {
    File tmpList = FILE_UTILS.createTempFile("javadoc", "", null, true, true);
    toExecute.createArgument().setValue("@" + tmpList.getAbsolutePath());
    return tmpList;
}

private Vector getSourceFilesToDoc() {
    Vector sourceFilesToDoc = (Vector) sourceFiles.clone();
    addSourceFiles(sourceFilesToDoc);
    return sourceFilesToDoc;
}

private void logAndExecuteCommand(Commandline toExecute, File tmpList) throws BuildException {
    log(toExecute.describeCommand(), Project.MSG_VERBOSE);
    log("Javadoc execution", Project.MSG_INFO);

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
        cleanupExecutionResources(tmpList, out, err);
    }
}

private void cleanupExecutionResources(File tmpList, JavadocOutputStream out, JavadocOutputStream err) {
    if (tmpList != null) {
        tmpList.delete();
    }
    
    out.logFlush();
    err.logFlush();
    try {
        out.close();
        err.close();
    } catch (IOException e) {
        // ignore
    }
}

private void cleanupTemporaryFile(File tmpList) {
    if (tmpList != null) {
        tmpList.delete();
    }
}