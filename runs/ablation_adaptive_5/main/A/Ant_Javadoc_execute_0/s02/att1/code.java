public void execute() throws BuildException {
    checkTaskName();
    checkPackageAndSourcePath();

    Path sourceDirs = createSourceDirectories();
    Vector packagesToDoc = collectPackages(sourceDirs);
    Vector sourceFilesToDoc = collectSourceFiles();

    checkPackagesToDoc(packagesToDoc, sourceFilesToDoc);
    log("Generating Javadoc", Project.MSG_INFO);

    Commandline command = createJavadocCommand(sourceDirs);
    File temporarySourceList = addSourceAndPackageArguments(
        command, packagesToDoc, sourceFilesToDoc);

    addPackageListArgument(command);
    log(command.describeCommand(), Project.MSG_VERBOSE);
    log("Javadoc execution", Project.MSG_INFO);

    executeJavadoc(command, temporarySourceList);
}

private Path createSourceDirectories() {
    Path sourceDirs = new Path(getProject());
    if (sourcePath != null) {
        sourceDirs.addExisting(sourcePath);
    }
    return sourceDirs;
}

private Vector collectPackages(Path sourceDirs) {
    Vector packagesToDoc = new Vector();
    parsePackages(packagesToDoc, sourceDirs);
    checkPackages(packagesToDoc, sourceDirs);
    return packagesToDoc;
}

private Vector collectSourceFiles() {
    Vector sourceFilesToDoc = (Vector) sourceFiles.clone();
    addSourceFiles(sourceFilesToDoc);
    return sourceFilesToDoc;
}

private Commandline createJavadocCommand(Path sourceDirs)
        throws BuildException {
    Commandline command = (Commandline) cmd.clone();
    command.setExecutable(getJavadocExecutable());

    generalJavadocArguments(command);
    doSourcePath(command, sourceDirs);
    doDoclet(command);
    doBootPath(command);
    doLinks(command);
    doGroup(command);
    doGroups(command);
    doDocFilesSubDirs(command);
    doJava14(command);
    addBreakIteratorArgument(command);

    if (useExternalFile) {
        writeExternalArgs(command);
    }

    return command;
}

private String getJavadocExecutable() {
    if (executable != null) {
        return executable;
    }
    return JavaEnvUtils.getJdkExecutable("javadoc");
}

private void addBreakIteratorArgument(Commandline command) {
    if (breakiterator && (doclet == null || JAVADOC_5)) {
        command.createArgument().setValue("-breakiterator");
    }
}

private File addSourceAndPackageArguments(
        Commandline command,
        Vector packagesToDoc,
        Vector sourceFilesToDoc) throws BuildException {
    File temporarySourceList = null;
    BufferedWriter writer = null;

    try {
        if (useExternalFile) {
            temporarySourceList = createTemporarySourceList(command);
            writer = new BufferedWriter(
                new FileWriter(temporarySourceList.getAbsolutePath(), true));
        }

        doSourceAndPackageNames(
            command,
            packagesToDoc,
            sourceFilesToDoc,
            useExternalFile,
            temporarySourceList,
            writer);

        return temporarySourceList;
    } catch (IOException e) {
        deleteTemporaryFile(temporarySourceList);
        throw new BuildException(
            "Error creating temporary file", e, getLocation());
    } finally {
        FileUtils.close(writer);
    }
}

private File createTemporarySourceList(Commandline command)
        throws IOException {
    File temporarySourceList = FILE_UTILS.createTempFile(
        "javadoc", "", null, true, true);

    command.createArgument().setValue(
        "@" + temporarySourceList.getAbsolutePath());

    return temporarySourceList;
}

private void addPackageListArgument(Commandline command) {
    if (packageList != null) {
        command.createArgument().setValue("@" + packageList);
    }
}

private void executeJavadoc(
        Commandline command,
        File temporarySourceList) throws BuildException {
    JavadocOutputStream out = new JavadocOutputStream(Project.MSG_INFO);
    JavadocOutputStream err = new JavadocOutputStream(Project.MSG_WARN);

    try {
        int returnCode = createExecutor(out, err, command).execute();
        checkReturnCode(returnCode);
    } catch (IOException e) {
        throw new BuildException(
            "Javadoc failed: " + e, e, getLocation());
    } finally {
        deleteTemporaryFile(temporarySourceList);
        closeOutputStreams(out, err);
    }
}

private Execute createExecutor(
        JavadocOutputStream out,
        JavadocOutputStream err,
        Commandline command) {
    Execute executor = new Execute(new PumpStreamHandler(out, err));
    executor.setAntRun(getProject());
    executor.setWorkingDirectory(null);
    executor.setCommandline(command.getCommandline());
    return executor;
}

private void checkReturnCode(int returnCode) throws BuildException {
    if (returnCode != 0 && failOnError) {
        throw new BuildException(
            "Javadoc returned " + returnCode, getLocation());
    }
}

private void deleteTemporaryFile(File temporaryFile) {
    if (temporaryFile != null) {
        temporaryFile.delete();
    }
}

private void closeOutputStreams(
        JavadocOutputStream out,
        JavadocOutputStream err) {
    out.logFlush();
    err.logFlush();
    FileUtils.close(out);
    FileUtils.close(err);
}