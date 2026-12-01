public void execute() throws org.apache.tools.ant.BuildException {
    validateRepository();

    Commandline commandLine = createListVersionedFilesCommand();
    File listOutput = null;
    File getInput = null;

    try {
        listOutput = createTemporaryFile();
        getInput = createTemporaryFile();

        runListVersionedFiles(commandLine, listOutput);
        prepareGetInput(listOutput, getInput);

        commandLine = createGetCommand(getInput);
        runGet(commandLine);
    } catch (IOException | ParseException e) {
        throw createExecutionException(commandLine, e);
    } finally {
        deleteTemporaryFile(listOutput);
        deleteTemporaryFile(getInput);
    }
}

private void validateRepository() {
    if (isBlank(repository)) {
        throw new BuildException("Required argument repository not specified");
    }
}

private Commandline createListVersionedFilesCommand() {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(getExecutable(PCLI_EXE));

    addArgument(commandLine, "lvf");
    addArgument(commandLine, "-z");
    addArgument(commandLine, "-aw");

    if (getWorkspace() != null) {
        addArgument(commandLine, "-sp" + getWorkspace());
    }

    addArgument(commandLine, "-pr" + getRepository());

    if (getUserId() != null) {
        addArgument(commandLine, "-id" + getUserId());
    }

    addProjects(commandLine);
    return commandLine;
}

private void addProjects(Commandline commandLine) {
    if (getPvcsproject() == null && getPvcsprojects().isEmpty()) {
        pvcsProject = "/";
    }

    if (getPvcsproject() != null) {
        addArgument(commandLine, getPvcsproject());
    }

    Enumeration projects = getPvcsprojects().elements();
    while (projects.hasMoreElements()) {
        PvcsProject project = (PvcsProject) projects.nextElement();
        String projectName = project.getName();

        if (isBlank(projectName)) {
            throw new BuildException(
                "name is a required attribute of pvcsproject");
        }

        addArgument(commandLine, projectName);
    }
}

private void runListVersionedFiles(Commandline commandLine, File output)
        throws IOException {
    log(commandLine.describeCommand(), Project.MSG_VERBOSE);

    int result;
    try (FileOutputStream stream = new FileOutputStream(output)) {
        result = runCmd(
            commandLine,
            new PumpStreamHandler(
                stream,
                new LogOutputStream(this, Project.MSG_WARN)));
    }

    if (Execute.isFailure(result) && !ignorerc) {
        throw new BuildException(
            "Failed executing: " + commandLine,
            getLocation());
    }

    if (!output.exists()) {
        throw new BuildException(
            "Communication between ant and pvcs failed. "
                + "No output generated from executing PVCS commandline "
                + "interface \"pcli\" and \"get\"");
    }
}

private void prepareGetInput(File listOutput, File getInput)
        throws IOException, ParseException {
    log("Creating folders", Project.MSG_INFO);
    createFolders(listOutput);
    massagePCLI(listOutput, getInput);
}

private Commandline createGetCommand(File getInput) {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(getExecutable(GET_EXE));

    if (!isBlank(getConfig())) {
        addArgument(commandLine, "-c" + getConfig());
    }

    addArgument(commandLine, "yes".equals(getForce()) ? "-Y" : "-N");
    addVersionSelection(commandLine);

    if (updateOnly) {
        addArgument(commandLine, "-U");
    }

    addArgument(commandLine, "@" + getInput.getAbsolutePath());
    return commandLine;
}

private void addVersionSelection(Commandline commandLine) {
    if (getPromotiongroup() != null) {
        addArgument(commandLine, "-G" + getPromotiongroup());
    } else if (getLabel() != null) {
        addArgument(commandLine, "-v" + getLabel());
    } else if (getRevision() != null) {
        addArgument(commandLine, "-r" + getRevision());
    }
}

private void runGet(Commandline commandLine) throws IOException {
    log("Getting files", Project.MSG_INFO);
    log("Executing " + commandLine, Project.MSG_VERBOSE);

    int result = runCmd(
        commandLine,
        new LogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN));

    if (result != 0 && !ignorerc) {
        throw new BuildException(
            "Failed executing: " + commandLine
                + ". Return code was " + result,
            getLocation());
    }
}

private File createTemporaryFile() throws IOException {
    return File.createTempFile("pvcs_ant_", ".log");
}

private void deleteTemporaryFile(File file) {
    if (file != null && file.exists() && !file.delete()) {
        file.deleteOnExit();
    }
}

private BuildException createExecutionException(
        Commandline commandLine, Exception cause) {
    String message = "Failed executing: " + commandLine
        + ". Exception: " + cause.getMessage();
    return new BuildException(message, cause, getLocation());
}

private void addArgument(Commandline commandLine, String value) {
    commandLine.createArgument().setValue(value);
}

private boolean isBlank(String value) {
    return value == null || value.trim().isEmpty();
}