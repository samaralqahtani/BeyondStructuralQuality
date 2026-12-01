public void execute() throws BuildException {
    checkTaskName();
    checkPackageAndSourcePath();

    Vector packagesToDoc = new Vector();
    Path sourceDirs = createSourceDirectories(packagesToDoc);
    Vector sourceFilesToDoc = createSourceFileList();

    checkPackagesToDoc(packagesToDoc, sourceFilesToDoc);

    log("Generating Javadoc", Project.MSG_INFO);

    Commandline toExecute = createJavadocCommand();
    configureJavadocCommand(toExecute, sourceDirs);

    File temporaryList = writeSourceAndPackageArguments(
        toExecute, packagesToDoc, sourceFilesToDoc);

    addPackageListArgument(toExecute);

    log(toExecute.describeCommand(), Project.MSG_VERBOSE);
    log("Javadoc execution", Project.MSG_INFO);

    executeJavadoc(toExecute, temporaryList);
}

private Path createSourceDirectories(Vector packagesToDoc) {
    Path sourceDirs = new Path(getProject());

    if (sourcePath != null) {
        sourceDirs.addExisting(sourcePath);
    }

    parsePackages(packagesToDoc, sourceDirs);
    checkPackages(packagesToDoc, sourceDirs);

    return sourceDirs;
}

private Vector createSourceFileList() {
    Vector sourceFilesToDoc = (Vector) sourceFiles.clone();
    addSourceFiles(sourceFilesToDoc);
    return sourceFilesToDoc;
}

private Commandline createJavadocCommand() {
    Commandline toExecute = (Commandline) cmd.clone();

    if (executable != null) {
        toExecute.setExecutable(executable);
    } else {
        toExecute.setExecutable(
            JavaEnvUtils.getJdkExecutable("javadoc"));
    }

    return toExecute;
}

private void configureJavadocCommand(Commandline toExecute,
                                     Path sourceDirs) {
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
}

private void addBreakIteratorArgument(Commandline toExecute) {
    if (breakiterator && (doclet == null || JAVADOC_5)) {
        toExecute.createArgument().setValue("-breakiterator");
    }
}

private File writeSourceAndPackageArguments(Commandline toExecute,
                                            Vector packagesToDoc,
                                            Vector sourceFilesToDoc) {
    File temporaryList = null;
    BufferedWriter writer = null;

    try {
        if (useExternalFile) {
            temporaryList = FILE_UTILS.createTempFile(
                "javadoc", "", null, true, true);
            toExecute.createArgument().setValue(
                "@" + temporaryList.getAbsolutePath());
            writer = new BufferedWriter(
                new FileWriter(temporaryList.getAbsolutePath(), true));
        }

        doSourceAndPackageNames(
            toExecute,
            packagesToDoc,
            sourceFilesToDoc,
            useExternalFile,
            temporaryList,
            writer);

        return temporaryList;
    } catch (IOException e) {
        deleteFile(temporaryList);
        throw new BuildException(
            "Error creating temporary file", e, getLocation());
    } finally {
        FileUtils.close(writer);
    }
}

private void addPackageListArgument(Commandline toExecute) {
    if (packageList != null) {
        toExecute.createArgument().setValue("@" + packageList);
    }
}

private void executeJavadoc(Commandline toExecute, File temporaryList) {
    JavadocOutputStream out =
        new JavadocOutputStream(Project.MSG_INFO);
    JavadocOutputStream err =
        new JavadocOutputStream(Project.MSG_WARN);
    Execute exe = new Execute(new PumpStreamHandler(out, err));

    exe.setAntRun(getProject());
    exe.setWorkingDirectory(null);

    try {
        exe.setCommandline(toExecute.getCommandline());
        handleJavadocResult(exe.execute());
    } catch (IOException e) {
        throw new BuildException(
            "Javadoc failed: " + e, e, getLocation());
    } finally {
        deleteFile(temporaryList);
        closeJavadocStreams(out, err);
    }
}

private void handleJavadocResult(int result) {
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
        // Ignore errors while closing the logging stream.
    }
}