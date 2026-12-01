public void execute() throws BuildException {
    checkTaskName();

    Path sourceDirs = createSourceDirs();
    Vector packagesToDoc = createPackagesToDoc(sourceDirs);
    Vector sourceFilesToDoc = createSourceFilesToDoc();

    checkPackagesToDoc(packagesToDoc, sourceFilesToDoc);
    log("Generating Javadoc", Project.MSG_INFO);

    Commandline toExecute = createJavadocCommand(sourceDirs);
    File temporaryList = null;

    try {
        temporaryList = addSourceAndPackageArguments(
            toExecute, packagesToDoc, sourceFilesToDoc);

        addPackageListArgument(toExecute);
        log(toExecute.describeCommand(), Project.MSG_VERBOSE);
        executeJavadoc(toExecute);
    } finally {
        deleteTemporaryFile(temporaryList);
    }
}

private Path createSourceDirs() {
    checkPackageAndSourcePath();

    Path sourceDirs = new Path(getProject());
    if (sourcePath != null) {
        sourceDirs.addExisting(sourcePath);
    }
    return sourceDirs;
}

private Vector createPackagesToDoc(Path sourceDirs) {
    Vector packagesToDoc = new Vector();
    parsePackages(packagesToDoc, sourceDirs);
    checkPackages(packagesToDoc, sourceDirs);
    return packagesToDoc;
}

private Vector createSourceFilesToDoc() {
    Vector sourceFilesToDoc = (Vector) sourceFiles.clone();
    addSourceFiles(sourceFilesToDoc);
    return sourceFilesToDoc;
}

private Commandline createJavadocCommand(Path sourceDirs) {
    Commandline toExecute = (Commandline) cmd.clone();
    toExecute.setExecutable(getJavadocExecutable());

    generalJavadocArguments(toExecute);
    doSourcePath(toExecute, sourceDirs);
    doDoclet(toExecute);
    doBootPath(toExecute);
    doLinks(toExecute);
    doGroup(toExecute);
    doGroups(toExecute);
    doDocFilesSubDirs(toExecute);
    doJava14(toExecute);
    addBreakIteratorArgument(toExecute);

    if (useExternalFile) {
        writeExternalArgs(toExecute);
    }
    return toExecute;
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

private File addSourceAndPackageArguments(Commandline command,
                                          Vector packagesToDoc,
                                          Vector sourceFilesToDoc) {
    File temporaryList = null;
    BufferedWriter writer = null;

    try {
        if (useExternalFile) {
            temporaryList = createTemporaryList(command);
            writer = new BufferedWriter(
                new FileWriter(temporaryList.getAbsolutePath(), true));
        }

        doSourceAndPackageNames(command, packagesToDoc, sourceFilesToDoc,
                                useExternalFile, temporaryList, writer);
        return temporaryList;
    } catch (IOException e) {
        deleteTemporaryFile(temporaryList);
        throw new BuildException("Error creating temporary file",
                                 e, getLocation());
    } finally {
        FileUtils.close(writer);
    }
}

private File createTemporaryList(Commandline command) throws IOException {
    File temporaryList =
        FILE_UTILS.createTempFile("javadoc", "", null, true, true);
    command.createArgument().setValue(
        "@" + temporaryList.getAbsolutePath());
    return temporaryList;
}

private void addPackageListArgument(Commandline command) {
    if (packageList != null) {
        command.createArgument().setValue("@" + packageList);
    }
}

private void executeJavadoc(Commandline command) {
    log("Javadoc execution", Project.MSG_INFO);

    JavadocOutputStream out = new JavadocOutputStream(Project.MSG_INFO);
    JavadocOutputStream err = new JavadocOutputStream(Project.MSG_WARN);
    Execute executor = new Execute(new PumpStreamHandler(out, err));

    executor.setAntRun(getProject());
    executor.setWorkingDirectory(null);

    try {
        executor.setCommandline(command.getCommandline());
        checkJavadocResult(executor.execute());
    } catch (IOException e) {
        throw new BuildException("Javadoc failed: " + e, e, getLocation());
    } finally {
        closeJavadocStreams(out, err);
    }
}

private void checkJavadocResult(int result) {
    if (result != 0 && failOnError) {
        throw new BuildException("Javadoc returned " + result,
                                 getLocation());
    }
}

private void closeJavadocStreams(JavadocOutputStream out,
                                 JavadocOutputStream err) {
    out.logFlush();
    err.logFlush();
    closeJavadocStream(out);
    closeJavadocStream(err);
}

private void closeJavadocStream(JavadocOutputStream stream) {
    try {
        stream.close();
    } catch (IOException e) {
        // Ignore errors while closing diagnostic output.
    }
}

private void deleteTemporaryFile(File file) {
    if (file != null) {
        file.delete();
    }
}