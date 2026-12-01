public void execute() throws BuildException {
    checkTaskName();
    checkPackageAndSourcePath();

    Vector packagesToDoc = new Vector();
    Path sourceDirs = createSourceDirectories();
    parsePackages(packagesToDoc, sourceDirs);
    checkPackages(packagesToDoc, sourceDirs);

    Vector sourceFilesToDoc = (Vector) sourceFiles.clone();
    addSourceFiles(sourceFilesToDoc);
    checkPackagesToDoc(packagesToDoc, sourceFilesToDoc);

    log("Generating Javadoc", Project.MSG_INFO);

    Commandline toExecute = createJavadocCommand(sourceDirs);
    File tmpList = createSourceList(toExecute, packagesToDoc,
                                    sourceFilesToDoc);

    try {
        addPackageList(toExecute);
        log(toExecute.describeCommand(), Project.MSG_VERBOSE);
        log("Javadoc execution", Project.MSG_INFO);
        executeJavadoc(toExecute);
    } finally {
        deleteTemporaryFile(tmpList);
    }
}

private Path createSourceDirectories() {
    Path sourceDirs = new Path(getProject());
    if (sourcePath != null) {
        sourceDirs.addExisting(sourcePath);
    }
    return sourceDirs;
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

private void addBreakIteratorArgument(Commandline commandline) {
    if (breakiterator && (doclet == null || JAVADOC_5)) {
        commandline.createArgument().setValue("-breakiterator");
    }
}

private File createSourceList(Commandline commandline,
                              Vector packagesToDoc,
                              Vector sourceFilesToDoc) {
    File tmpList = null;
    BufferedWriter writer = null;
    boolean completed = false;

    try {
        if (useExternalFile) {
            tmpList = FILE_UTILS.createTempFile(
                "javadoc", "", null, true, true);
            commandline.createArgument().setValue(
                "@" + tmpList.getAbsolutePath());
            writer = new BufferedWriter(
                new FileWriter(tmpList.getAbsolutePath(), true));
        }

        doSourceAndPackageNames(commandline, packagesToDoc,
                                sourceFilesToDoc, useExternalFile,
                                tmpList, writer);
        completed = true;
        return tmpList;
    } catch (IOException e) {
        throw new BuildException("Error creating temporary file",
                                 e, getLocation());
    } finally {
        FileUtils.close(writer);
        if (!completed) {
            deleteTemporaryFile(tmpList);
        }
    }
}

private void addPackageList(Commandline commandline) {
    if (packageList != null) {
        commandline.createArgument().setValue("@" + packageList);
    }
}

private void executeJavadoc(Commandline commandline) {
    JavadocOutputStream out =
        new JavadocOutputStream(Project.MSG_INFO);
    JavadocOutputStream err =
        new JavadocOutputStream(Project.MSG_WARN);
    Execute execute = new Execute(new PumpStreamHandler(out, err));

    execute.setAntRun(getProject());
    execute.setWorkingDirectory(null);

    try {
        execute.setCommandline(commandline.getCommandline());
        checkJavadocResult(execute.execute());
    } catch (IOException e) {
        throw new BuildException("Javadoc failed: " + e,
                                 e, getLocation());
    } finally {
        closeJavadocOutput(out);
        closeJavadocOutput(err);
    }
}

private void checkJavadocResult(int result) {
    if (result != 0 && failOnError) {
        throw new BuildException("Javadoc returned " + result,
                                 getLocation());
    }
}

private void closeJavadocOutput(JavadocOutputStream stream) {
    stream.logFlush();
    try {
        stream.close();
    } catch (IOException e) {
        // Ignore errors while closing Javadoc output.
    }
}

private void deleteTemporaryFile(File file) {
    if (file != null) {
        file.delete();
    }
}