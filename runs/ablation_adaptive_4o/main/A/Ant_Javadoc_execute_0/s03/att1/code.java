public void execute() throws BuildException {
    checkTaskName();
    checkPackageAndSourcePath();

    Path sourceDirs = initializeSourceDirs();
    Vector packagesToDoc = collectPackagesToDoc(sourceDirs);
    Vector sourceFilesToDoc = prepareSourceFilesToDoc();

    validateDocumentationInputs(packagesToDoc, sourceFilesToDoc);

    log("Generating Javadoc", Project.MSG_INFO);

    Commandline toExecute = prepareCommandline();
    configureJavadocArguments(toExecute, sourceDirs, packagesToDoc, sourceFilesToDoc);

    executeJavadoc(toExecute, packagesToDoc, sourceFilesToDoc);
}

private Path initializeSourceDirs() {
    Path sourceDirs = new Path(getProject());
    if (sourcePath != null) {
        sourceDirs.addExisting(sourcePath);
    }
    return sourceDirs;
}

private Vector collectPackagesToDoc(Path sourceDirs) {
    Vector packagesToDoc = new Vector();
    parsePackages(packagesToDoc, sourceDirs);
    checkPackages(packagesToDoc, sourceDirs);
    return packagesToDoc;
}

private Vector prepareSourceFilesToDoc() {
    Vector sourceFilesToDoc = (Vector) sourceFiles.clone();
    addSourceFiles(sourceFilesToDoc);
    return sourceFilesToDoc;
}

private void validateDocumentationInputs(Vector packagesToDoc, Vector sourceFilesToDoc) {
    checkPackagesToDoc(packagesToDoc, sourceFilesToDoc);
}

private Commandline prepareCommandline() {
    Commandline toExecute = (Commandline) cmd.clone();
    if (executable != null) {
        toExecute.setExecutable(executable);
    } else {
        toExecute.setExecutable(JavaEnvUtils.getJdkExecutable("javadoc"));
    }
    return toExecute;
}

private void configureJavadocArguments(Commandline toExecute, Path sourceDirs, Vector packagesToDoc, Vector sourceFilesToDoc) {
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

    handleSourceAndPackageNames(toExecute, packagesToDoc, sourceFilesToDoc);
}

private void handleSourceAndPackageNames(Commandline toExecute, Vector packagesToDoc, Vector sourceFilesToDoc) {
    File tmpList = null;
    BufferedWriter srcListWriter = null;

    try {
        if (useExternalFile) {
            tmpList = FILE_UTILS.createTempFile("javadoc", "", null, true, true);
            toExecute.createArgument().setValue("@" + tmpList.getAbsolutePath());
            srcListWriter = new BufferedWriter(new FileWriter(tmpList.getAbsolutePath(), true));
        }

        doSourceAndPackageNames(toExecute, packagesToDoc, sourceFilesToDoc, useExternalFile, tmpList, srcListWriter);
    } catch (IOException e) {
        if (tmpList != null) tmpList.delete();
        throw new BuildException("Error creating temporary file", e, getLocation());
    } finally {
        FileUtils.close(srcListWriter);
    }

    if (packageList != null) {
        toExecute.createArgument().setValue("@" + packageList);
    }
}

private void executeJavadoc(Commandline toExecute, Vector packagesToDoc, Vector sourceFilesToDoc) {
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
        cleanupExecution(out, err);
    }
}

private void cleanupExecution(JavadocOutputStream out, JavadocOutputStream err) {
    out.logFlush();
    err.logFlush();
    try {
        out.close();
        err.close();
    } catch (IOException e) {
        // ignore
    }
}