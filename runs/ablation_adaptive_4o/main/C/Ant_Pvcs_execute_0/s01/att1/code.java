public void execute() throws org.apache.tools.ant.BuildException {
    validateRepository();

    Commandline commandLine = buildInitialCommandLine();

    File tmp = null;
    File tmp2 = null;
    try {
        tmp = createTempFile();
        tmp2 = createTempFile();

        log(commandLine.describeCommand(), Project.MSG_VERBOSE);
        executeCommand(commandLine, tmp);

        validateTempFile(tmp);

        log("Creating folders", Project.MSG_INFO);
        createFolders(tmp);

        log("Processing PCLI output", Project.MSG_INFO);
        massagePCLI(tmp, tmp2);

        commandLine = buildGetCommandLine(tmp2);
        log("Getting files", Project.MSG_INFO);
        log("Executing " + commandLine.toString(), Project.MSG_VERBOSE);
        executeCommand(commandLine, null);

    } catch (IOException | ParseException e) {
        handleExecutionException(commandLine, e);
    } finally {
        deleteTempFile(tmp);
        deleteTempFile(tmp2);
    }
}

private void validateRepository() {
    if (repository == null || repository.trim().isEmpty()) {
        throw new BuildException("Required argument repository not specified");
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

    if (getUserId() != null) {
        commandLine.createArgument().setValue("-id" + getUserId());
    }

    if (getPvcsproject() == null && getPvcsprojects().isEmpty()) {
        pvcsProject = "/";
    }

    addProjectsToCommandLine(commandLine);

    return commandLine;
}

private void addProjectsToCommandLine(Commandline commandLine) {
    if (getPvcsproject() != null) {
        commandLine.createArgument().setValue(getPvcsproject());
    }

    Enumeration e = getPvcsprojects().elements();
    while (e.hasMoreElements()) {
        String projectName = ((PvcsProject) e.nextElement()).getName();
        if (projectName == null || projectName.trim().isEmpty()) {
            throw new BuildException("name is a required attribute of pvcsproject");
        }
        commandLine.createArgument().setValue(projectName);
    }
}

private File createTempFile() throws IOException {
    Random rand = new Random(System.currentTimeMillis());
    return new File("pvcs_ant_" + rand.nextLong() + ".log");
}

private void executeCommand(Commandline commandLine, File outputFile) throws IOException {
    int result;
    try (FileOutputStream fos = outputFile != null ? new FileOutputStream(outputFile) : null) {
        ExecuteStreamHandler streamHandler = outputFile != null
                ? new PumpStreamHandler(fos, new LogOutputStream(this, Project.MSG_WARN))
                : new LogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN);
        result = runCmd(commandLine, streamHandler);
    }

    if (Execute.isFailure(result) && !ignorerc) {
        throw new BuildException("Failed executing: " + commandLine.toString(), getLocation());
    }
}

private void validateTempFile(File tmp) {
    if (!tmp.exists()) {
        throw new BuildException("Communication between ant and pvcs failed. No output generated from executing PVCS commandline interface \"pcli\" and \"get\"");
    }
}

private Commandline buildGetCommandLine(File tmp2) {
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

    commandLine.createArgument().setValue("@" + tmp2.getAbsolutePath());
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