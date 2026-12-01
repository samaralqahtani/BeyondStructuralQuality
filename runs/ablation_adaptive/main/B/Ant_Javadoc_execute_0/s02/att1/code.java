public void execute() throws BuildException {
    checkTaskName();
    Vector packagesToDoc = new Vector();
    Path sourceDirs = getSourceDirs();

    parsePackages(packagesToDoc, sourceDirs);
    checkPackages(packagesToDoc, sourceDirs);

    Vector sourceFilesToDoc = getSourceFilesToDoc();
    checkPackagesToDoc(packagesToDoc, sourceFilesToDoc);

    log("Generating Javadoc", Project.MSG_INFO);

    Commandline toExecute = getCommandlineToExecute();
    setJavadocArguments(toExecute, sourceDirs);
    setExternalArgsIfRequired(toExecute);

    File tmpList = null;
    BufferedWriter srcListWriter = null;

    try {
        if (useExternalFile) {
            tmpList = createTempFileForJavadoc();
            srcListWriter = new BufferedWriter(new FileWriter(tmpList.getAbsolutePath(), true));
            setSourceAndPackageNames(toExecute, packagesToDoc, sourceFilesToDoc, tmpList, srcListWriter);
        }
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

    log("Javadoc execution", Project.MSG_INFO);

    executeJavadoc(toExecute);
}

private Path getSourceDirs() {
    Path sourceDirs = new Path(getProject());
    checkPackageAndSourcePath();
    if (sourcePath != null) {
        sourceDirs.addExisting(sourcePath);
    }
    return sourceDirs;
}

private Vector getSourceFilesToDoc() {
    return (Vector) sourceFiles.clone();
}

private Commandline getCommandlineToExecute() {
    Commandline toExecute = (Commandline) cmd.clone();
    if (executable != null) {
        toExecute.setExecutable(executable);
    } else {
        toExecute.setExecutable(JavaEnvUtils.getJdkExecutable("javadoc"));
    }
    return toExecute;
}

private void setJavadocArguments(Commandline toExecute, Path sourceDirs) {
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
}

private void setExternalArgsIfRequired(Commandline toExecute) {
    if (useExternalFile) {
        writeExternalArgs(toExecute);
    }
}

private File createTempFileForJavadoc() throws IOException {
    File tmpList = FILE_UTILS.createTempFile("javadoc", "", null, true, true);
    toExecute.createArgument().setValue("@" + tmpList.getAbsolutePath());
    return tmpList;
}

private void executeJavadoc(Commandline toExecute) {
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
        out.logFlush();
        err.logFlush();
        closeStreams(out, err);
    }
}

private void closeStreams(JavadocOutputStream out, JavadocOutputStream err) {
    try {
        out.close();
        err.close();
    } catch (IOException e) {
        // ignore
    }
}