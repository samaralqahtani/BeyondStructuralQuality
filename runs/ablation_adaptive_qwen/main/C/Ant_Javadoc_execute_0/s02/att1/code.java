public void execute() throws BuildException {
    checkTaskName();
    Vector packagesToDoc = new Vector();
    Path sourceDirs = new Path(getProject());

    prepareSourcePaths(packagesToDoc, sourceDirs);
    Vector sourceFilesToDoc = prepareSourceFiles();
    
    checkPackagesToDoc(packagesToDoc, sourceFilesToDoc);
    
    log("Generating Javadoc", Project.MSG_INFO);

    Commandline toExecute = buildCommandLine();
    addJavadocArguments(toExecute, sourceDirs, packagesToDoc, sourceFilesToDoc);

    File tmpList = null;
    BufferedWriter srcListWriter = null;

    try {
        tmpList = handleExternalFileUsage(toExecute);
        srcListWriter = createSourceListWriter(tmpList);
        
        doSourceAndPackageNames(
            toExecute, packagesToDoc, sourceFilesToDoc,
            useExternalFile, tmpList, srcListWriter);
            
        handlePackageList(toExecute);
        executeJavadoc(toExecute, tmpList);
        
    } catch (IOException e) {
        cleanupTemporaryFile(tmpList);
        throw new BuildException("Error creating temporary file", e, getLocation());
    } finally {
        FileUtils.close(srcListWriter);
    }
}

private void prepareSourcePaths(Vector packagesToDoc, Path sourceDirs) {
    checkPackageAndSourcePath();
    if (sourcePath != null) {
        sourceDirs.addExisting(sourcePath);
    }
    parsePackages(packagesToDoc, sourceDirs);
    checkPackages(packagesToDoc, sourceDirs);
}

private Vector prepareSourceFiles() {
    Vector sourceFilesToDoc = (Vector) sourceFiles.clone();
    addSourceFiles(sourceFilesToDoc);
    return sourceFilesToDoc;
}

private Commandline buildCommandLine() {
    Commandline toExecute = (Commandline) cmd.clone();
    if (executable != null) {
        toExecute.setExecutable(executable);
    } else {
        toExecute.setExecutable(JavaEnvUtils.getJdkExecutable("javadoc"));
    }
    return toExecute;
}

private void addJavadocArguments(Commandline toExecute, Path sourceDirs, 
                                Vector packagesToDoc, Vector sourceFilesToDoc) {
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

private File handleExternalFileUsage(Commandline toExecute) throws IOException {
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

private void handlePackageList(Commandline toExecute) {
    if (packageList != null) {
        toExecute.createArgument().setValue("@" + packageList);
    }
    log(toExecute.describeCommand(), Project.MSG_VERBOSE);
}

private void executeJavadoc(Commandline toExecute, File tmpList) throws BuildException {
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

private void cleanupTemporaryFile(File tmpList) {
    if (tmpList != null) {
        tmpList.delete();
    }
}

private void cleanupExecutionResources(File tmpList, JavadocOutputStream out, 
                                      JavadocOutputStream err) {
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