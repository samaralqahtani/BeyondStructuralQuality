public void execute() throws BuildException {
    checkTaskName();
    ExecutionContext context = prepareExecutionContext();
    Commandline toExecute = buildCommandLine(context);
    
    log("Generating Javadoc", Project.MSG_INFO);
    log(toExecute.describeCommand(), Project.MSG_VERBOSE);
    log("Javadoc execution", Project.MSG_INFO);
    
    executeJavadoc(toExecute, context);
}

private ExecutionContext prepareExecutionContext() throws BuildException {
    Vector packagesToDoc = new Vector();
    Path sourceDirs = new Path(getProject());
    
    checkPackageAndSourcePath();
    
    if (sourcePath != null) {
        sourceDirs.addExisting(sourcePath);
    }
    
    parsePackages(packagesToDoc, sourceDirs);
    checkPackages(packagesToDoc, sourceDirs);
    
    Vector sourceFilesToDoc = (Vector) sourceFiles.clone();
    addSourceFiles(sourceFilesToDoc);
    checkPackagesToDoc(packagesToDoc, sourceFilesToDoc);
    
    return new ExecutionContext(packagesToDoc, sourceDirs, sourceFilesToDoc);
}

private Commandline buildCommandLine(ExecutionContext context) {
    Commandline toExecute = (Commandline) cmd.clone();
    setupExecutable(toExecute);
    addJavadocArguments(toExecute, context);
    return toExecute;
}

private void setupExecutable(Commandline toExecute) {
    if (executable != null) {
        toExecute.setExecutable(executable);
    } else {
        toExecute.setExecutable(JavaEnvUtils.getJdkExecutable("javadoc"));
    }
}

private void addJavadocArguments(Commandline toExecute, ExecutionContext context) {
    generalJavadocArguments(toExecute);
    doSourcePath(toExecute, context.sourceDirs);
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
    
    handleExternalFileArguments(toExecute, context);
}

private void handleExternalFileArguments(Commandline toExecute, ExecutionContext context) {
    if (useExternalFile) {
        writeExternalArgs(toExecute);
    }
    
    File tmpList = null;
    BufferedWriter srcListWriter = null;
    
    try {
        if (useExternalFile) {
            tmpList = FILE_UTILS.createTempFile("javadoc", "", null, true, true);
            toExecute.createArgument().setValue("@" + tmpList.getAbsolutePath());
            srcListWriter = new BufferedWriter(new FileWriter(tmpList.getAbsolutePath(), true));
        }
        
        doSourceAndPackageNames(toExecute, context.packagesToDoc, context.sourceFilesToDoc,
                               useExternalFile, tmpList, srcListWriter);
                               
    } catch (IOException e) {
        if (tmpList != null) {
            tmpList.delete();
        }
        throw new BuildException("Error creating temporary file", e, getLocation());
    } finally {
        FileUtils.close(srcListWriter);
    }
    
    if (packageList != null) {
        toExecute.createArgument().setValue("@" + packageList);
    }
}

private void executeJavadoc(Commandline toExecute, ExecutionContext context) throws BuildException {
    JavadocOutputStream out = new JavadocOutputStream(Project.MSG_INFO);
    JavadocOutputStream err = new JavadocOutputStream(Project.MSG_WARN);
    Execute exe = new Execute(new PumpStreamHandler(out, err));
    exe.setAntRun(getProject());
    exe.setWorkingDirectory(null);
    
    File tmpList = null;
    
    try {
        exe.setCommandline(toExecute.getCommandline());
        int ret = exe.execute();
        if (ret != 0 && failOnError) {
            throw new BuildException("Javadoc returned " + ret, getLocation());
        }
    } catch (IOException e) {
        throw new BuildException("Javadoc failed: " + e, e, getLocation());
    } finally {
        cleanupExecutionResources(out, err, tmpList);
    }
}

private void cleanupExecutionResources(JavadocOutputStream out, JavadocOutputStream err, File tmpList) {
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

private static class ExecutionContext {
    final Vector packagesToDoc;
    final Path sourceDirs;
    final Vector sourceFilesToDoc;
    
    ExecutionContext(Vector packagesToDoc, Path sourceDirs, Vector sourceFilesToDoc) {
        this.packagesToDoc = packagesToDoc;
        this.sourceDirs = sourceDirs;
        this.sourceFilesToDoc = sourceFilesToDoc;
    }
}