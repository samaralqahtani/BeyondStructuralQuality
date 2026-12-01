public void execute() throws BuildException {
    checkTaskName();
    Vector packagesToDoc = new Vector();
    Path sourceDirs = setupSourceDirs();

    parsePackages(packagesToDoc, sourceDirs);
    checkPackages(packagesToDoc, sourceDirs);

    Vector sourceFilesToDoc = setupSourceFilesToDoc();

    checkPackagesToDoc(packagesToDoc, sourceFilesToDoc);

    log("Generating Javadoc", Project.MSG_INFO);

    Commandline toExecute = setupCommandline();

    if (useExternalFile) {
        writeExternalArgs(toExecute);
    }

    File tmpList = null;
    BufferedWriter srcListWriter = null;

    try {
        if (useExternalFile) {
            tmpList = setupTempFile();
            toExecute.createArgument().setValue("@" + tmpList.getAbsolutePath());
            srcListWriter = new BufferedWriter(new FileWriter(tmpList.getAbsolutePath(), true));
        }

        doSourceAndPackageNames(toExecute, packagesToDoc, sourceFilesToDoc, useExternalFile, tmpList, srcListWriter);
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

private Path setupSourceDirs() {
    Path sourceDirs = new Path(getProject());
    checkPackageAndSourcePath();
    if (sourcePath != null) {
        sourceDirs.addExisting(sourcePath);
    }
    return sourceDirs;
}

private Vector setupSourceFilesToDoc() {
    Vector sourceFilesToDoc = (Vector) sourceFiles.clone();
    addSourceFiles(sourceFilesToDoc);
    return sourceFilesToDoc;
}

private Commandline setupCommandline() {
    Commandline toExecute = (Commandline) cmd.clone();
    if (executable != null) {
        toExecute.setExecutable(executable);
    } else {
        toExecute.setExecutable(JavaEnvUtils.getJdkExecutable("javadoc"));
    }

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
    return toExecute;
}

private File setupTempFile() throws IOException {
    File tmpList = FILE_UTILS.createTempFile("javadoc", "", null, true, true);
    return tmpList;
}

private void executeJavadoc(Commandline toExecute) throws BuildException {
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
        try {
            out.close();
            err.close();
        } catch (IOException e) {
            // ignore
        }
    }
}