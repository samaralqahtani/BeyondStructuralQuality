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

    File tmpList = null;
    try (BufferedWriter srcListWriter = prepareExternalFile(toExecute)) {
        tmpList = writeSourceAndPackageNames(toExecute, packagesToDoc, sourceFilesToDoc, srcListWriter);
        executeJavadoc(toExecute, tmpList);
    } catch (IOException e) {
        handleIOException(tmpList, e);
    } finally {
        cleanupTemporaryFile(tmpList);
    }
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

    if (packageList != null) {
        toExecute.createArgument().setValue("@" + packageList);
    }
}

private BufferedWriter prepareExternalFile(Commandline toExecute) throws IOException {
    if (useExternalFile) {
        File tmpList = FILE_UTILS.createTempFile("javadoc", "", null, true, true);
        toExecute.createArgument().setValue("@" + tmpList.getAbsolutePath());
        return new BufferedWriter(new FileWriter(tmpList.getAbsolutePath(), true));
    }
    return null;
}

private File writeSourceAndPackageNames(Commandline toExecute, Vector packagesToDoc, Vector sourceFilesToDoc, BufferedWriter srcListWriter) throws IOException {
    File tmpList = null;
    if (useExternalFile) {
        tmpList = FILE_UTILS.createTempFile("javadoc", "", null, true, true);
        toExecute.createArgument().setValue("@" + tmpList.getAbsolutePath());
        doSourceAndPackageNames(toExecute, packagesToDoc, sourceFilesToDoc, useExternalFile, tmpList, srcListWriter);
    }
    return tmpList;
}

private void executeJavadoc(Commandline toExecute, File tmpList) throws IOException {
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
    } finally {
        out.logFlush();
        err.logFlush();
        out.close();
        err.close();
    }
}

private void handleIOException(File tmpList, IOException e) throws BuildException {
    if (tmpList != null) {
        tmpList.delete();
    }
    throw new BuildException("Error creating temporary file", e, getLocation());
}

private void cleanupTemporaryFile(File tmpList) {
    if (tmpList != null) {
        tmpList.delete();
    }
}