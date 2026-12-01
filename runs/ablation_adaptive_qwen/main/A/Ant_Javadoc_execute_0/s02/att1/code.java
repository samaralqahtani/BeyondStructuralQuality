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
    
    prepareCommandline(context);
    setupExternalFiles(context);
    setupArguments(context);
    executeCommand(context);
}

private void prepareCommandline(ExecutionContext context) {
    context.toExecute = (Commandline) cmd.clone();
    setExecutable(context.toExecute);
}

private void setExecutable(Commandline toExecute) {
    if (executable != null) {
        toExecute.setExecutable(executable);
    } else {
        toExecute.setExecutable(JavaEnvUtils.getJdkExecutable("javadoc"));
    }
}

private void setupExternalFiles(ExecutionContext context) throws BuildException {
    if (useExternalFile) {
        createTemporaryFile(context);
    }
}

private void createTemporaryFile(ExecutionContext context) throws BuildException {
    try {
        context.tmpList = FILE_UTILS.createTempFile("javadoc", "", null, true, true);
        context.toExecute.createArgument().setValue("@" + context.tmpList.getAbsolutePath());
        context.srcListWriter = new BufferedWriter(
            new FileWriter(context.tmpList.getAbsolutePath(), true));
    } catch (IOException e) {
        if (context.tmpList != null) {
            context.tmpList.delete();
        }
        throw new BuildException("Error creating temporary file", e, getLocation());
    }
}

private void setupArguments(ExecutionContext context) {
    addGeneralArguments(context);
    addSourcePathArguments(context);
    addDocletArguments(context);
    addBootPathArguments(context);
    addLinkArguments(context);
    addGroupArguments(context);
    addGroupsArguments(context);
    addDocFilesSubDirsArguments(context);
    addJava14Arguments(context);
    addBreakIteratorArgument(context);
    handleExternalFileArguments(context);
    handlePackageList(context);
}

private void addGeneralArguments(ExecutionContext context) {
    generalJavadocArguments(context.toExecute);
}

private void addSourcePathArguments(ExecutionContext context) {
    doSourcePath(context.toExecute, context.sourceDirs);
}

private void addDocletArguments(ExecutionContext context) {
    doDoclet(context.toExecute);
}

private void addBootPathArguments(ExecutionContext context) {
    doBootPath(context.toExecute);
}

private void addLinkArguments(ExecutionContext context) {
    doLinks(context.toExecute);
}

private void addGroupArguments(ExecutionContext context) {
    doGroup(context.toExecute);
}

private void addGroupsArguments(ExecutionContext context) {
    doGroups(context.toExecute);
}

private void addDocFilesSubDirsArguments(ExecutionContext context) {
    doDocFilesSubDirs(context.toExecute);
}

private void addJava14Arguments(ExecutionContext context) {
    doJava14(context.toExecute);
}

private void addBreakIteratorArgument(ExecutionContext context) {
    if (breakiterator && (doclet == null || JAVADOC_5)) {
        context.toExecute.createArgument().setValue("-breakiterator");
    }
}

private void handleExternalFileArguments(ExecutionContext context) {
    if (useExternalFile) {
        writeExternalArgs(context.toExecute);
    }
}

private void handlePackageList(ExecutionContext context) {
    if (packageList != null) {
        context.toExecute.createArgument().setValue("@" + packageList);
    }
}

private void executeCommand(ExecutionContext context) throws BuildException {
    log(context.toExecute.describeCommand(), Project.MSG_VERBOSE);
    log("Javadoc execution", Project.MSG_INFO);
    
    runJavadocProcess(context);
}

private void runJavadocProcess(ExecutionContext context) throws BuildException {
    context.out = new JavadocOutputStream(Project.MSG_INFO);
    context.err = new JavadocOutputStream(Project.MSG_WARN);
    Execute exe = new Execute(new PumpStreamHandler(context.out, context.err));
    exe.setAntRun(getProject());
    exe.setWorkingDirectory(null);
    
    try {
        exe.setCommandline(context.toExecute.getCommandline());
        int ret = exe.execute();
        if (ret != 0 && failOnError) {
            throw new BuildException("Javadoc returned " + ret, getLocation());
        }
    } catch (IOException e) {
        throw new BuildException("Javadoc failed: " + e, e, getLocation());
    }
}

private void cleanupResources(ExecutionContext context) {
    if (context.tmpList != null) {
        context.tmpList.delete();
    }
    
    if (context.out != null) {
        context.out.logFlush();
    }
    
    if (context.err != null) {
        context.err.logFlush();
    }
    
    closeStreams(context);
    FileUtils.close(context.srcListWriter);
}

private void closeStreams(ExecutionContext context) {
    try {
        if (context.out != null) {
            context.out.close();
        }
        if (context.err != null) {
            context.err.close();
        }
    } catch (IOException e) {
        // ignore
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