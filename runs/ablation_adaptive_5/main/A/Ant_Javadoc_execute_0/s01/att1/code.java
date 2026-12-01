public void execute() throws BuildException {
    checkTaskName();

    Vector packagesToDoc = new Vector();
    Path sourceDirs = createSourceDirs(packagesToDoc);
    Vector sourceFilesToDoc = createSourceFilesToDoc();

    checkPackagesToDoc(packagesToDoc, sourceFilesToDoc);
    log("Generating Javadoc", Project.MSG_INFO);

    Commandline command = createJavadocCommand(sourceDirs);
    File temporarySourceList = createSourceAndPackageList(
        command, packagesToDoc, sourceFilesToDoc);

    try {
        addPackageList(command);
        log(command.describeCommand(), Project.MSG_VERBOSE);
        executeJavadoc(command);
    } finally {
        deleteTemporaryFile(temporarySourceList);
    }
}

private Path createSourceDirs(Vector packagesToDoc) {
    Path sourceDirs = new Path(getProject());

    checkPackageAndSourcePath();
    if (sourcePath != null) {
        sourceDirs.addExisting(sourcePath);
    }

    parsePackages(packagesToDoc, sourceDirs);
    checkPackages(packagesToDoc, sourceDirs);
    return sourceDirs;
}

private Vector createSourceFilesToDoc() {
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
    return executable != null
        ? executable
        : JavaEnvUtils.getJdkExecutable("javadoc");
}

private void addBreakIteratorArgument(Commandline command) {
    if (breakiterator && (doclet == null || JAVADOC_5)) {
        command.createArgument().setValue("-breakiterator");
    }
}

private File createSourceAndPackageList(
        Commandline command,
        Vector packagesToDoc,
        Vector sourceFilesToDoc) throws BuildException {
    File temporaryFile = null;
    BufferedWriter writer = null;

    try {
        if (useExternalFile) {
            temporaryFile = FILE_UTILS.createTempFile(
                "javadoc", "", null, true, true);
            command.createArgument().setValue(
                "@" + temporaryFile.getAbsolutePath());
            writer = new BufferedWriter(
                new FileWriter(temporaryFile.getAbsolutePath(), true));
        }

        doSourceAndPackageNames(
            command,
            packagesToDoc,
            sourceFilesToDoc,
            useExternalFile,
            temporaryFile,
            writer);

        return temporaryFile;
    } catch (IOException e) {
        deleteTemporaryFile(temporaryFile);
        throw new BuildException(
            "Error creating temporary file", e, getLocation());
    } finally {
        FileUtils.close(writer);
    }
}

private void addPackageList(Commandline command) {
    if (packageList != null) {
        command.createArgument().setValue("@" + packageList);
    }
}

private void executeJavadoc(Commandline command) throws BuildException {
    log("Javadoc execution", Project.MSG_INFO);

    JavadocOutputStream out = new JavadocOutputStream(Project.MSG_INFO);
    JavadocOutputStream err = new JavadocOutputStream(Project.MSG_WARN);

    try {
        Execute executor = createJavadocExecutor(out, err);
        executor.setCommandline(command.getCommandline());

        int result = executor.execute();
        handleExecutionResult(result);
    } catch (IOException e) {
        throw new BuildException(
            "Javadoc failed: " + e, e, getLocation());
    } finally {
        closeOutputStreams(out, err);
    }
}

private Execute createJavadocExecutor(
        JavadocOutputStream out,
        JavadocOutputStream err) {
    Execute executor = new Execute(new PumpStreamHandler(out, err));
    executor.setAntRun(getProject());
    executor.setWorkingDirectory(null);
    return executor;
}

private void handleExecutionResult(int result) {
    if (result != 0 && failOnError) {
        throw new BuildException(
            "Javadoc returned " + result, getLocation());
    }
}

private void closeOutputStreams(
        JavadocOutputStream out,
        JavadocOutputStream err) {
    out.logFlush();
    err.logFlush();
    closeOutputStream(out);
    closeOutputStream(err);
}

private void closeOutputStream(JavadocOutputStream stream) {
    try {
        stream.close();
    } catch (IOException ignored) {
        // Ignore errors while closing Javadoc output streams.
    }
}

private void deleteTemporaryFile(File file) {
    if (file != null) {
        file.delete();
    }
}