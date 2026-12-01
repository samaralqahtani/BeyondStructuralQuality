public void execute() throws BuildException {
    checkTaskName();
    validateConfiguration();

    Vector packagesToDoc = collectPackagesToDoc();
    Vector sourceFilesToDoc = collectSourceFilesToDoc();

    log("Generating Javadoc", Project.MSG_INFO);

    Commandline toExecute = prepareCommandline(packagesToDoc, sourceFilesToDoc);

    executeJavadoc(toExecute);
}

private void validateConfiguration() {
    checkPackageAndSourcePath();
    if (sourcePath != null) {
        Path sourceDirs = new Path(getProject());
        sourceDirs.addExisting(sourcePath);
    }
}

private Vector collectPackagesToDoc() {
    Vector packagesToDoc = new Vector();
    Path sourceDirs = new Path(getProject());
    if (sourcePath != null) {
        sourceDirs.addExisting(sourcePath);
    }
    parsePackages(packagesToDoc, sourceDirs);
    checkPackages(packagesToDoc, sourceDirs);
    return packagesToDoc;
}

private Vector collectSourceFilesToDoc() {
    Vector sourceFilesToDoc = (Vector) sourceFiles.clone();
    addSourceFiles(sourceFilesToDoc);
    checkPackagesToDoc(new Vector(), sourceFilesToDoc);
    return sourceFilesToDoc;
}

private Commandline prepareCommandline(Vector packagesToDoc, Vector sourceFilesToDoc) {
    Commandline toExecute = (Commandline) cmd.clone();
    toExecute.setExecutable(executable != null ? executable : JavaEnvUtils.getJdkExecutable("javadoc"));

    addJavadocArguments(toExecute, packagesToDoc, sourceFilesToDoc);

    if (useExternalFile) {
        writeExternalArguments(toExecute, packagesToDoc, sourceFilesToDoc);
    }

    if (packageList != null) {
        toExecute.createArgument().setValue("@" + packageList);
    }

    log(toExecute.describeCommand(), Project.MSG_VERBOSE);
    return toExecute;
}

private void addJavadocArguments(Commandline toExecute, Vector packagesToDoc, Vector sourceFilesToDoc) {
    generalJavadocArguments(toExecute);
    doSourcePath(toExecute, new Path(getProject()));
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

private void writeExternalArguments(Commandline toExecute, Vector packagesToDoc, Vector sourceFilesToDoc) {
    File tmpList = null;
    BufferedWriter srcListWriter = null;

    try {
        tmpList = FILE_UTILS.createTempFile("javadoc", "", null, true, true);
        toExecute.createArgument().setValue("@" + tmpList.getAbsolutePath());
        srcListWriter = new BufferedWriter(new FileWriter(tmpList.getAbsolutePath(), true));
        doSourceAndPackageNames(toExecute, packagesToDoc, sourceFilesToDoc, true, tmpList, srcListWriter);
    } catch (IOException e) {
        if (tmpList != null) {
            tmpList.delete();
        }
        throw new BuildException("Error creating temporary file", e, getLocation());
    } finally {
        FileUtils.close(srcListWriter);
    }
}

private void executeJavadoc(Commandline toExecute) {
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