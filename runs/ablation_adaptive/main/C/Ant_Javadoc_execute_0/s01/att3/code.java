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
    writeExternalArgsIfNeeded(toExecute);

    File tmpList = null;
    BufferedWriter srcListWriter = null;

    try {
        tmpList = createTempListIfNeeded(toExecute);
        srcListWriter = getBufferedWriter(tmpList);
        doSourceAndPackageNames(toExecute, packagesToDoc, sourceFilesToDoc, useExternalFile, tmpList, srcListWriter);
    } catch (IOException e) {
        deleteTempList(tmpList);
        throw new BuildException("Error creating temporary file", e, getLocation());
    } finally {
        FileUtils.close(srcListWriter);
    }

    setPackageList(toExecute);
    log(toExecute.describeCommand(), Project.MSG_VERBOSE);

    log("Javadoc execution", Project.MSG_INFO);

    executeJavadoc(toExecute);
}

// ... rest of the methods remain the same