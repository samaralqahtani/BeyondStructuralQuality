public void execute() throws BuildException {
    Vector packagesToDoc = preparePackagesToDocument();
    Vector sourceFilesToDoc = prepareSourceFilesToDocument();
    Commandline toExecute = prepareCommandLine();

    BufferedWriter srcListWriter = null;
    File tmpList = null;
    try {
        if (useExternalFile) {
            tmpList = createTempFile();
            toExecute.createArgument().setValue("@" + tmpList.getAbsolutePath());
            srcListWriter = new BufferedWriter(new FileWriter(tmpList.getAbsolutePath(), true));
        }

        addSourceAndPackageNames(toExecute, packagesToDoc, sourceFilesToDoc, useExternalFile, tmpList, srcListWriter);
        if (packageList != null) {
            toExecute.createArgument().setValue("@" + packageList);
        }
        log(toExecute.describeCommand(), Project.MSG_VERBOSE);

        executeJavadoc(toExecute);
    } catch (IOException e) {
        throw new BuildException("Error creating temporary file", e, getLocation());
    } finally {
        FileUtils.close(srcListWriter);
        if (tmpList != null) {
            tmpList.delete();
        }
    }
}

private Vector preparePackagesToDocument() {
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

private Vector prepareSourceFilesToDocument() {
    Vector sourceFilesToDoc = (Vector) sourceFiles.clone();
    addSourceFiles(sourceFilesToDoc);
    checkPackagesToDoc(packagesToDoc, sourceFilesToDoc);

    return sourceFilesToDoc;
}

private Commandline prepareCommandLine() {
    log("Generating Javadoc", Project.MSG_INFO);

    Commandline toExecute = (Commandline) cmd.clone();
    if (executable != null) {
        toExecute.setExecutable(executable);
    } else {
        toExecute.setExecutable(JavaEnvUtils.getJdkExecutable("javadoc"));
    }

    addJavadocArguments(toExecute);
    if (useExternalFile) {
        writeExternalArgs(toExecute);
    }

    return toExecute;
}

private void addJavadocArguments(Commandline toExecute) {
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

private File createTempFile() throws IOException {
    return FILE_UTILS.createTempFile("javadoc", "", null, true, true);
}

private void executeJavadoc(Commandline toExecute) throws IOException {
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

private void addSourceAndPackageNames(Commandline toExecute, Vector packagesToDoc, Vector sourceFilesToDoc, boolean useExternalFile, File tmpList, BufferedWriter srcListWriter) throws IOException {
    if (useExternalFile) {
        for (Enumeration e = packagesToDoc.elements(); e.hasMoreElements();) {
            String packageName = (String) e.nextElement();
            srcListWriter.write(packageName);
            srcListWriter.newLine();
        }
        for (Enumeration e = sourceFilesToDoc.elements(); e.hasMoreElements();) {
            String sourceFileName = (String) e.nextElement();
            srcListWriter.write(sourceFileName);
            srcListWriter.newLine();
        }
    } else {
        for (Enumeration e = packagesToDoc.elements(); e.hasMoreElements();) {
            String packageName = (String) e.nextElement();
            toExecute.createArgument().setValue(packageName);
        }
        for (Enumeration e = sourceFilesToDoc.elements(); e.hasMoreElements();) {
            String sourceFileName = (String) e.nextElement();
            toExecute.createArgument().setValue(sourceFileName);
        }
    }
}