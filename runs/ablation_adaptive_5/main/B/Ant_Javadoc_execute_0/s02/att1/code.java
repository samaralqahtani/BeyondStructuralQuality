public void execute() throws BuildException {
    checkTaskName();
    checkPackageAndSourcePath();

    Path sourceDirs = createSourceDirs();
    Vector packagesToDoc = createPackagesToDoc(sourceDirs);
    Vector sourceFilesToDoc = createSourceFilesToDoc();

    checkPackagesToDoc(packagesToDoc, sourceFilesToDoc);
    log("Generating Javadoc", Project.MSG_INFO);

    Commandline toExecute = createJavadocCommand(sourceDirs);
    File tmpList = addSourceAndPackageNames(
        toExecute, packagesToDoc, sourceFilesToDoc);

    addPackageList(toExecute);
    log(toExecute.describeCommand(), Project.MSG_VERBOSE);
    log("Javadoc execution", Project.MSG_INFO);

    executeJavadoc(toExecute, tmpList);
}

private Path createSourceDirs() {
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

private void addBreakIteratorArgument(Commandline toExecute) {
    if (breakiterator && (doclet == null || JAVADOC_5)) {
        toExecute.createArgument().setValue("-breakiterator");
    }
}

private File addSourceAndPackageNames(Commandline toExecute,
                                      Vector packagesToDoc,
                                      Vector sourceFilesToDoc) {
    File tmpList = null;
    BufferedWriter srcListWriter = null;

    try {
        if (useExternalFile) {
            tmpList = createTemporarySourceList(toExecute);
            srcListWriter = new BufferedWriter(
                new FileWriter(tmpList.getAbsolutePath(), true));
        }

        doSourceAndPackageNames(
            toExecute,
            packagesToDoc,
            sourceFilesToDoc,
            useExternalFile,
            tmpList,
            srcListWriter);

        return tmpList;
    } catch (IOException e) {
        deleteFile(tmpList);
        throw new BuildException(
            "Error creating temporary file", e, getLocation());
    } finally {
        FileUtils.close(srcListWriter);
    }
}

private File createTemporarySourceList(Commandline toExecute)
    throws IOException {
    File tmpList = FILE_UTILS.createTempFile(
        "javadoc", "", null, true, true);
    toExecute.createArgument().setValue(
        "@" + tmpList.getAbsolutePath());
    return tmpList;
}

private void addPackageList(Commandline toExecute) {
    if (packageList != null) {
        toExecute.createArgument().setValue("@" + packageList);
    }
}

private void executeJavadoc(Commandline toExecute, File tmpList) {
    JavadocOutputStream out = new JavadocOutputStream(Project.MSG_INFO);
    JavadocOutputStream err = new JavadocOutputStream(Project.MSG_WARN);

    try {
        Execute exe = createExecute(out, err);
        exe.setCommandline(toExecute.getCommandline());

        int result = exe.execute();
        checkExecutionResult(result);
    } catch (IOException e) {
        throw new BuildException(
            "Javadoc failed: " + e, e, getLocation());
    } finally {
        deleteFile(tmpList);
        closeOutputStreams(out, err);
    }
}

private Execute createExecute(JavadocOutputStream out,
                              JavadocOutputStream err) {
    Execute exe = new Execute(new PumpStreamHandler(out, err));
    exe.setAntRun(getProject());
    exe.setWorkingDirectory(null);
    return exe;
}

private void checkExecutionResult(int result) {
    if (result != 0 && failOnError) {
        throw new BuildException(
            "Javadoc returned " + result, getLocation());
    }
}

private void deleteFile(File file) {
    if (file != null) {
        file.delete();
    }
}

private void closeOutputStreams(JavadocOutputStream out,
                                JavadocOutputStream err) {
    out.logFlush();
    err.logFlush();
    closeOutputStream(out);
    closeOutputStream(err);
}

private void closeOutputStream(JavadocOutputStream stream) {
    try {
        stream.close();
    } catch (IOException e) {
        // Ignore errors while closing Javadoc output streams.
    }
}