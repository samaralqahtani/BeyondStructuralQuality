public void execute() throws org.apache.tools.ant.BuildException {
    validateInputs();
    Commandline commandLine = buildInitialCommandLine();

    File lvfOutputFile = null;
    File transformedOutputFile = null;

    try {
        lvfOutputFile = createTempFile();
        transformedOutputFile = createTempFile();

        executeCommand(commandLine, lvfOutputFile);

        validateCommandExecution(lvfOutputFile);

        log("Creating folders", Project.MSG_INFO);
        createFolders(lvfOutputFile);

        massagePCLI(lvfOutputFile, transformedOutputFile);

        Commandline getCommandLine = buildGetCommandLine(transformedOutputFile);
        log("Getting files", Project.MSG_INFO);
        executeCommand(getCommandLine, null);

    } catch (IOException | ParseException e) {
        handleExecutionException(commandLine, e);
    } finally {
        deleteTempFile(lvfOutputFile);
        deleteTempFile(transformedOutputFile);
    }
}

private void validateInputs() {
    if (repository == null || repository.trim().isEmpty()) {
        throw new BuildException("Required argument repository not specified");
    }

    if (getPvcsproject() == null && getPvcsprojects().isEmpty()) {
        pvcsProject = "/";
    }

    Enumeration<?> projects = getPvcsprojects().elements();
    while (projects.hasMoreElements()) {
        String projectName = ((PvcsProject) projects.nextElement()).getName();
        if (projectName == null || projectName.trim().isEmpty()) {
            throw new BuildException("name is a required attribute of pvcsproject");
        }
    }
}

private Commandline buildInitialCommandLine() {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(getExecutable(PCLI_EXE));
    commandLine.createArgument().setValue("lvf");
    commandLine.createArgument().setValue("-z");
    commandLine.createArgument().setValue("-aw");

    if (getWorkspace() != null) {
        commandLine.createArgument().setValue("-sp" + getWorkspace());
    }
    commandLine.createArgument().setValue("-pr" + getRepository());

    String uid = getUserId();
    if (uid != null) {
        commandLine.createArgument().setValue("-id" + uid);
    }

    if (getPvcsproject() != null) {
        commandLine.createArgument().setValue(getPvcsproject());
    }

    Enumeration<?> projects = getPvcsprojects().elements();
    while (projects.hasMoreElements()) {
        commandLine.createArgument().setValue(((PvcsProject) projects.nextElement()).getName());
    }

    return commandLine;
}

private File createTempFile() throws IOException {
    return File.createTempFile("pvcs_ant_", ".log");
}

private void executeCommand(Commandline commandLine, File outputFile) throws IOException {
    log(commandLine.describeCommand(), Project.MSG_VERBOSE);

    int result;
    try (FileOutputStream fos = outputFile != null ? new FileOutputStream(outputFile) : null) {
        result = runCmd(commandLine, new PumpStreamHandler(fos, new LogOutputStream(this, Project.MSG_WARN)));
    }

    if (Execute.isFailure(result) && !ignorerc) {
        throw new BuildException("Failed executing: " + commandLine.toString(), getLocation());
    }
}

private void validateCommandExecution(File lvfOutputFile) {
    if (!lvfOutputFile.exists()) {
        throw new BuildException("Communication between ant and pvcs failed. No output generated from executing PVCS commandline interface \"pcli\" and \"get\"");
    }
}

private Commandline buildGetCommandLine(File transformedOutputFile) {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(getExecutable(GET_EXE));

    if (getConfig() != null && !getConfig().isEmpty()) {
        commandLine.createArgument().setValue("-c" + getConfig());
    }

    commandLine.createArgument().setValue(getForce() != null && getForce().equals("yes") ? "-Y" : "-N");

    if (getPromotiongroup() != null) {
        commandLine.createArgument().setValue("-G" + getPromotiongroup());
    } else if (getLabel() != null) {
        commandLine.createArgument().setValue("-v" + getLabel());
    } else if (getRevision() != null) {
        commandLine.createArgument().setValue("-r" + getRevision());
    }

    if (updateOnly) {
        commandLine.createArgument().setValue("-U");
    }

    commandLine.createArgument().setValue("@" + transformedOutputFile.getAbsolutePath());
    return commandLine;
}

private void handleExecutionException(Commandline commandLine, Exception e) {
    String msg = "Failed executing: " + commandLine.toString() + ". Exception: " + e.getMessage();
    throw new BuildException(msg, getLocation());
}

private void deleteTempFile(File file) {
    if (file != null && file.exists()) {
        file.delete();
    }
}