public void execute() throws BuildException {
    checkTaskName();
    
    // Initialize core data structures
    Vector packagesToDoc = new Vector();
    Path sourceDirs = initializeSourcePaths(packagesToDoc);
    
    // Process source files and packages
    Vector sourceFilesToDoc = processSourceFiles();
    checkPackagesToDoc(packagesToDoc, sourceFilesToDoc);
    
    log("Generating Javadoc", Project.MSG_INFO);
    
    // Build command line
    Commandline toExecute = buildCommandLine();
    
    // Configure javadoc arguments
    configureJavadocArguments(toExecute, sourceDirs, packagesToDoc, sourceFilesToDoc);
    
    // Execute javadoc
    executeJavadoc(toExecute);
}

private Path initializeSourcePaths(Vector packagesToDoc) {
    checkPackageAndSourcePath();
    
    Path sourceDirs = new Path(getProject());
    if (sourcePath != null) {
        sourceDirs.addExisting(sourcePath);
    }
    
    parsePackages(packagesToDoc, sourceDirs);
    checkPackages(packagesToDoc, sourceDirs);
    
    return sourceDirs;
}

private Vector processSourceFiles() {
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

private void configureJavadocArguments(Commandline toExecute, Path sourceDirs, 
                                      Vector packagesToDoc, Vector sourceFilesToDoc) 
    throws BuildException {
    
    // General javadoc arguments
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
    
    // Handle external file usage
    File tmpList = null;
    BufferedWriter srcListWriter = null;
    
    try {
        if (useExternalFile) {
            writeExternalArgs(toExecute);
            tmpList = FILE_UTILS.createTempFile("javadoc", "", null, true, true);
            toExecute.createArgument().setValue("@" + tmpList.getAbsolutePath());
            srcListWriter = new BufferedWriter(
                new FileWriter(tmpList.getAbsolutePath(), true));
        }
        
        doSourceAndPackageNames(toExecute, packagesToDoc, sourceFilesToDoc,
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
    
    log(toExecute.describeCommand(), Project.MSG_VERBOSE);
}

private void executeJavadoc(Commandline toExecute) throws BuildException {
    log("Javadoc execution", Project.MSG_INFO);
    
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
        // Cleanup temporary files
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
}