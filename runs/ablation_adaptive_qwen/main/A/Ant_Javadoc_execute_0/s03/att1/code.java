public void execute() throws BuildException {
    validateConfiguration();
    
    ExecutionContext context = prepareExecutionContext();
    
    try {
        executeJavadoc(context);
    } finally {
        cleanupResources(context);
    }
}

private void validateConfiguration() throws BuildException {
    checkTaskName();
    checkPackageAndSourcePath();
}

private ExecutionContext prepareExecutionContext() throws BuildException {
    ExecutionContext context = new ExecutionContext();
    
    setupSourcePaths(context);
    parsePackages(context);
    checkPackages(context);
    addSourceFiles(context);
    checkPackagesToDoc(context);
    
    return context;
}

private void setupSourcePaths(ExecutionContext context) {
    context.sourceDirs = new Path(getProject());
    if (sourcePath != null) {
        context.sourceDirs.addExisting(sourcePath);
    }
}

private void parsePackages(ExecutionContext context) {
    context.packagesToDoc = new Vector();
    parsePackages(context.packagesToDoc, context.sourceDirs);
}

private void checkPackages(ExecutionContext context) {
    checkPackages(context.packagesToDoc, context.sourceDirs);
}

private void addSourceFiles(ExecutionContext context) {
    context.sourceFilesToDoc = (Vector) sourceFiles.clone();
    addSourceFiles(context.sourceFilesToDoc);
}

private void checkPackagesToDoc(ExecutionContext context) {
    checkPackagesToDoc(context.packagesToDoc, context.sourceFilesToDoc);
}

private void executeJavadoc(ExecutionContext context) throws BuildException {
    log("Generating Javadoc", Project.MSG_INFO);
    
    buildCommandLine(context);
    setupTemporaryFiles(context);
    executeCommand(context);
}

private void buildCommandLine(ExecutionContext context) {
    context.toExecute = (Commandline) cmd.clone();
    setExecutable(context.toExecute);
    addJavadocArguments(context);
}

private void setExecutable(Commandline toExecute) {
    if (executable != null) {
        toExecute.setExecutable(executable);
    } else {
        toExecute.setExecutable(JavaEnvUtils.getJdkExecutable("javadoc"));
    }
}

private void addJavadocArguments(ExecutionContext context) {
    generalJavadocArguments(context.toExecute);
    doSourcePath(context.toExecute, context.sourceDirs);
    doDoclet(context.toExecute);
    doBootPath(context.toExecute);
    doLinks(context.toExecute);
    doGroup(context.toExecute);
    doGroups(context.toExecute);
    doDocFilesSubDirs(context.toExecute);
    doJava14(context.toExecute);
    
    if (breakiterator && (doclet == null || JAVADOC_5)) {
        context.toExecute.createArgument().setValue("-breakiterator");
    }
}

private void setupTemporaryFiles(ExecutionContext context) throws BuildException {
    if (useExternalFile) {
        writeExternalArgs(context.toExecute);
        createTempFileForSources(context);
    }
}

private void createTempFileForSources(ExecutionContext context) throws BuildException {
    try {
        context.tmpList = FILE_UTILS.createTempFile("javadoc", "", null, true, true);
        context.toExecute.createArgument().setValue("@" + context.tmpList.getAbsolutePath());
        context.srcListWriter = new BufferedWriter(new FileWriter(context.tmpList.getAbsolutePath(), true));
        
        doSourceAndPackageNames(
            context.toExecute, 
            context.packagesToDoc, 
            context.sourceFilesToDoc,
            useExternalFile, 
            context.tmpList, 
            context.srcListWriter
        );
    } catch (IOException e) {
        if (context.tmpList != null) {
            context.tmpList.delete();
        }
        throw new BuildException("Error creating temporary file", e, getLocation());
    } finally {
        FileUtils.close(context.srcListWriter);
    }
}

private void executeCommand(ExecutionContext context) throws BuildException {
    addPackageListArgument(context);
    logCommand(context);
    
    runJavadocProcess(context);
}

private void addPackageListArgument(ExecutionContext context) {
    if (packageList != null) {
        context.toExecute.createArgument().setValue("@" + packageList);
    }
}

private void logCommand(ExecutionContext context) {
    log(context.toExecute.describeCommand(), Project.MSG_VERBOSE);
    log("Javadoc execution", Project.MSG_INFO);
}

private void runJavadocProcess(ExecutionContext context) throws BuildException {
    JavadocOutputStream out = new JavadocOutputStream(Project.MSG_INFO);
    JavadocOutputStream err = new JavadocOutputStream(Project.MSG_WARN);
    
    try {
        Execute exe = new Execute(new PumpStreamHandler(out, err));
        exe.setAntRun(getProject());
        exe.setWorkingDirectory(null);
        exe.setCommandline(context.toExecute.getCommandline());
        
        int ret = exe.execute();
        if (ret != 0 && failOnError) {
            throw new BuildException("Javadoc returned " + ret, getLocation());
        }
    } catch (IOException e) {
        throw new BuildException("Javadoc failed: " + e, e, getLocation());
    } finally {
        context.out = out;
        context.err = err;
    }
}

private void cleanupResources(ExecutionContext context) {
    if (context.tmpList != null) {
        context.tmpList.delete();
    }
    
    if (context.out != null) {
        context.out.logFlush();
        context.err.logFlush();
        try {
            context.out.close();
            context.err.close();
        } catch (IOException e) {
            // ignore
        }
    }
}

private static class ExecutionContext {
    Vector packagesToDoc;
    Path sourceDirs;
    Vector sourceFilesToDoc;
    Commandline toExecute;
    File tmpList;
    BufferedWriter srcListWriter;
    JavadocOutputStream out;
    JavadocOutputStream err;
}