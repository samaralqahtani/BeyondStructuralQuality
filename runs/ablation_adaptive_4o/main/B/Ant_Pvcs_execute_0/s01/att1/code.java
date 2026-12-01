public void execute() throws BuildException {
    validateRepository();
    Commandline commandLine = buildInitialCommandLine();

    File tmp = null;
    File tmp2 = null;
    try {
        tmp = createTempFile();
        tmp2 = createTempFile();

        executeCommand(commandLine, tmp);

        validateCommandOutput(tmp);

        log("Creating folders", Project.MSG_INFO);
        createFolders(tmp);

        log("Processing PCLI output", Project.MSG_INFO);
        massagePCLI(tmp, tmp2);

        Commandline getCommandLine = buildGetCommandLine(tmp2);
        executeGetCommand(getCommandLine);

    } catch (IOException | ParseException e) {
        handleExecutionException(commandLine, e);
    } finally {
        cleanupTempFiles(tmp, tmp2);
    }
}

private void validateRepository() throws BuildException {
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

    if (getPvcsproject() != null) {
        commandLine.createArgument().setValue(getPvcsproject());
    }

    addPvcsProjectsToCommandLine(commandLine);

    return commandLine;
}

private void addPvcsProjectsToCommandLine(Commandline commandLine) {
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
    log(commandLine.describeCommand(), Project.MSG_VERBOSE);
    try (FileOutputStream fos = new FileOutputStream(outputFile)) {
        int result = runCmd(commandLine, new PumpStreamHandler(fos, new LogOutputStream(this, Project.MSG_WARN)));
        if (Execute.isFailure(result) && !ignorerc) {
            throw new BuildException("Failed executing: " + commandLine.toString(), getLocation());
        }
    }
}

private void validateCommandOutput(File tmp) throws BuildException {
    if (!tmp.exists()) {
        throw new BuildException("Communication between ant and pvcs failed. No output generated.");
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

private void executeGetCommand(Commandline commandLine) throws IOException {
    log("Getting files", Project.MSG_INFO);
    log("Executing " + commandLine.toString(), Project.MSG_VERBOSE);

    int result = runCmd(commandLine, new LogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN));
    if (result != 0 && !ignorerc) {
        throw new BuildException("Failed executing: " + commandLine.toString() + ". Return code was " + result, getLocation());
    }
}

private void handleExecutionException(Commandline commandLine, Exception e) throws BuildException {
    String msg = "Failed executing: " + commandLine.toString() + ". Exception: " + e.getMessage();
    throw new BuildException(msg, getLocation());
}

private void cleanupTempFiles(File tmp, File tmp2) {
    if (tmp != null && tmp.exists()) {
        tmp.delete();
    }
    if (tmp2 != null && tmp2.exists()) {
        tmp2.delete();
    }
}