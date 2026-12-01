public void execute() throws org.apache.tools.ant.BuildException {
    validateRepository();

    Commandline commandLine = createListCommand();
    File listOutput = null;
    File getInput = null;

    try {
        Random random = new Random(System.currentTimeMillis());
        listOutput = createTemporaryFile(random);
        getInput = createTemporaryFile(random);

        executeListCommand(commandLine, listOutput);
        processListOutput(listOutput, getInput);

        configureGetCommand(commandLine, getInput);
        executeGetCommand(commandLine);
    } catch (IOException | ParseException e) {
        throw createExecutionException(commandLine, e);
    } finally {
        deleteTemporaryFile(listOutput);
        deleteTemporaryFile(getInput);
    }
}

private void validateRepository() {
    if (repository == null || repository.trim().isEmpty()) {
        throw new BuildException("Required argument repository not specified");
    }
}

private Commandline createListCommand() {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(getExecutable(PCLI_EXE));

    addArgument(commandLine, "lvf");
    addArgument(commandLine, "-z");
    addArgument(commandLine, "-aw");
    addOptionalPrefixedArgument(commandLine, "-sp", getWorkspace());
    addArgument(commandLine, "-pr" + getRepository());
    addOptionalPrefixedArgument(commandLine, "-id", getUserId());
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

    Enumeration<?> projects = getPvcsprojects().elements();
    while (projects.hasMoreElements()) {
        PvcsProject project = (PvcsProject) projects.nextElement();
        String projectName = project.getName();

        if (projectName == null || projectName.trim().isEmpty()) {
            throw new BuildException(
                "name is a required attribute of pvcsproject");
        }

        addArgument(commandLine, projectName);
    }
}

private File createTemporaryFile(Random random) {
    return new File("pvcs_ant_" + random.nextLong() + ".log");
}

private void executeListCommand(Commandline commandLine, File output)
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

private void processListOutput(File listOutput, File getInput)
        throws IOException, ParseException {
    log("Creating folders", Project.MSG_INFO);
    createFolders(listOutput);

    // Normalize PCLI output so the get command can process the paths.
    massagePCLI(listOutput, getInput);
}

private void configureGetCommand(Commandline commandLine, File getInput) {
    commandLine.clearArgs();
    commandLine.setExecutable(getExecutable(GET_EXE));

    addOptionalNonEmptyPrefixedArgument(commandLine, "-c", getConfig());
    addArgument(commandLine, "yes".equals(getForce()) ? "-Y" : "-N");
    addVersionSelectionArgument(commandLine);

    if (updateOnly) {
        addArgument(commandLine, "-U");
    }

    addArgument(commandLine, "@" + getInput.getAbsolutePath());
}

private void addVersionSelectionArgument(Commandline commandLine) {
    if (getPromotiongroup() != null) {
        addArgument(commandLine, "-G" + getPromotiongroup());
    } else if (getLabel() != null) {
        addArgument(commandLine, "-v" + getLabel());
    } else if (getRevision() != null) {
        addArgument(commandLine, "-r" + getRevision());
    }
}

private void executeGetCommand(Commandline commandLine) throws IOException {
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

private void addOptionalPrefixedArgument(
        Commandline commandLine, String prefix, String value) {
    if (value != null) {
        addArgument(commandLine, prefix + value);
    }
}

private void addOptionalNonEmptyPrefixedArgument(
        Commandline commandLine, String prefix, String value) {
    if (value != null && !value.isEmpty()) {
        addArgument(commandLine, prefix + value);
    }
}

private void addArgument(Commandline commandLine, String value) {
    commandLine.createArgument().setValue(value);
}

private BuildException createExecutionException(
        Commandline commandLine, Exception cause) {
    String message = "Failed executing: " + commandLine
        + ". Exception: " + cause.getMessage();
    return new BuildException(message, cause, getLocation());
}

private void deleteTemporaryFile(File file) {
    if (file != null) {
        file.delete();
    }
}