public void execute() throws BuildException {
    checkTaskName();
    Vector packagesToDoc = initializePackagesToDoc();
    Vector sourceFilesToDoc = initializeSourceFilesToDoc();
    Commandline toExecute = initializeCommandline();
    setJavadocArguments(toExecute);
    executeJavadoc(toExecute, packagesToDoc, sourceFilesToDoc);
}

private Vector initializePackagesToDoc() {
    Vector packagesToDoc = new Vector();
    Path sourceDirs = new Path(getProject());
    checkPackageAndSourcePath();
    if (sourcePath != null) {
        sourceDirs.addExisting(sourcePath);
    }
    parsePackages(packagesToDoc, sourceDirs);
    checkPackages(packagesToDoc, sourceDirs);
    return packagesToDoc;
}

private Vector initializeSourceFilesToDoc() {
    Vector sourceFilesToDoc = (Vector) sourceFiles.clone();
    addSourceFiles(sourceFilesToDoc);
    checkPackagesToDoc(packagesToDoc, sourceFilesToDoc);
    return sourceFilesToDoc;
}

private Commandline initializeCommandline() {
    Commandline toExecute = (Commandline) cmd.clone();
    if (executable != null) {
        toExecute.setExecutable(executable);
    } else {
        toExecute.setExecutable(JavaEnvUtils.getJdkExecutable("javadoc"));
    }
    return toExecute;
}

private void setJavadocArguments(Commandline toExecute) {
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
}

private void executeJavadoc(Commandline toExecute, Vector packagesToDoc, Vector sourceFilesToDoc) {
    File tmpList = null;
    BufferedWriter srcListWriter = null;
    try {
        if (useExternalFile) {
            tmpList = createTempFileForExternalUse(toExecute);
            srcListWriter = new BufferedWriter(new FileWriter(tmpList.getAbsolutePath(), true));
        }
        doSourceAndPackageNames(toExecute, packagesToDoc, sourceFilesToDoc, useExternalFile, tmpList, srcListWriter);
    } catch (IOException e) {
        handleIOException(tmpList, e);
    } finally {
        FileUtils.close(srcListWriter);
    }
    if (packageList != null) {
        toExecute.createArgument().setValue("@" + packageList);
    }
    log(toExecute.describeCommand(), Project.MSG_VERBOSE);
    log("Javadoc execution", Project.MSG_INFO);
    executeCommand(toExecute, tmpList);
}

private File createTempFileForExternalUse(Commandline toExecute) throws IOException {
    File tmpList = FILE_UTILS.createTempFile("javadoc", "", null, true, true);
    toExecute.createArgument().setValue("@" + tmpList.getAbsolutePath());
    return tmpList;
}

private void handleIOException(File tmpList, IOException e) {
    if (tmpList != null) {
        tmpList.delete();
    }
    throw new BuildException("Error creating temporary file", e, getLocation());
}

private void executeCommand(Commandline toExecute, File tmpList) {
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
        cleanUp(tmpList, out, err);
    }
}

private void cleanUp(File tmpList, JavadocOutputStream out, JavadocOutputStream err) {
    if (tmpList != null) {
        tmpList.delete();
        tmpList = null;
    }
    out.logFlush();
    err.logFlush();
    try {
        out.close();
        err.close();
    } catch (IOException e) {
        // ignore
    }
}