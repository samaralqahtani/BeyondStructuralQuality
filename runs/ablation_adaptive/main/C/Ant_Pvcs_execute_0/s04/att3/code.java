public void execute() throws BuildException {
    validateRepository();

    Commandline commandLine = buildCommandLine();

    File tmp = createTempFile();
    File tmp2 = createTempFile();
    try {
        int result = executeCommand(commandLine, tmp);

        validateExecution(result, commandLine, tmp);

        createFolders(tmp);

        massagePCLI(tmp, tmp2);

        commandLine = buildGetCommandLine(tmp2);

        result = executeGetCommand(commandLine);

        validateGetExecution(result, commandLine);
    } catch (Exception e) {
        handleException(e, commandLine);
    } finally {
        deleteTempFiles(tmp, tmp2);
    }
}

private void validateRepository() {
    if (repository == null || repository.trim().equals("")) {
        throw new BuildException("Required argument repository not specified");
    }
}

private Commandline buildCommandLine() {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(getExecutable(PCLI_EXE));
    // ... rest of the command line building
    return commandLine;
}

private File createTempFile() {
    Random rand = new Random(System.currentTimeMillis());
    return new File("pvcs_ant_" + rand.nextLong() + ".log");
}

private int executeCommand(Commandline commandLine, File tmp) throws IOException {
    FileOutputStream fos = new FileOutputStream(tmp);
    try {
        return runCmd(commandLine, new PumpStreamHandler(fos, new LogOutputStream(this, Project.MSG_WARN)));
    } finally {
        FileUtils.close(fos);
    }
}

private void validateExecution(int result, Commandline commandLine, File tmp) {
    if (Execute.isFailure(result) && !ignorerc) {
        throw new BuildException("Failed executing: " + commandLine.toString(), getLocation());
    }
    if (!tmp.exists()) {
        throw new BuildException("Communication between ant and pvcs failed. No output generated from executing PVCS commandline interface \"pcli\" and \"get\"");
    }
}

private Commandline buildGetCommandLine(File tmp2) {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(getExecutable(GET_EXE));
    // ... rest of the command line building
    return commandLine;
}

private int executeGetCommand(Commandline commandLine) throws IOException {
    return runCmd(commandLine, new LogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN));
}

private void validateGetExecution(int result, Commandline commandLine) {
    if (result != 0 && !ignorerc) {
        throw new BuildException("Failed executing: " + commandLine.toString() + ". Return code was " + result, getLocation());
    }
}

private void handleException(Exception e, Commandline commandLine) {
    throw new BuildException("Failed executing: " + commandLine.toString() + ". Exception: " + e.getMessage(), getLocation());
}

private void deleteTempFiles(File... files) {
    for (File file : files) {
        if (file != null) {
            file.delete();
        }
    }
}